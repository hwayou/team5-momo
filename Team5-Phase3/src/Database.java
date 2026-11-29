import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

final class Database implements AutoCloseable {
    final Connection connection;

    Database(Connection connection) throws SQLException {
        this.connection = connection;
        connection.setAutoCommit(false);
    }

    static Database open(Path config, ConsoleInput input) throws Exception {
        Properties settings = new Properties();
        try (Reader reader = Files.newBufferedReader(config, StandardCharsets.UTF_8)) {
            settings.load(reader);
        }
        String url = settings.getProperty("db.url", "jdbc:oracle:thin:@//localhost:1521/orcl").trim();
        String user = settings.getProperty("db.user", "").trim();
        String password = settings.getProperty("db.password", "");
        if (user.isEmpty()) user = input.text("Oracle 사용자: ", 128);
        char[] entered = null;
        if (password.isEmpty()) {
            entered = input.password("Oracle 비밀번호: ");
            password = new String(entered);
        }
        Properties credentials = new Properties();
        credentials.setProperty("user", user);
        credentials.setProperty("password", password);
        credentials.setProperty("oracle.net.CONNECT_TIMEOUT", "10000");
        credentials.setProperty("oracle.jdbc.ReadTimeout", "60000");
        try {
            Database db = new Database(DriverManager.getConnection(url, credentials));
            System.out.println("Oracle 연결 완료: " + user);
            return db;
        } finally {
            if (entered != null) Arrays.fill(entered, '\0');
            credentials.remove("password");
        }
    }

    PreparedStatement prepare(String sql, Object... args) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        try {
            statement.setQueryTimeout(30);
            for (int i = 0; i < args.length; i++) statement.setObject(i + 1, args[i]);
            return statement;
        } catch (SQLException e) {
            statement.close();
            throw e;
        }
    }

    int update(String sql, Object... args) throws SQLException {
        try (PreparedStatement statement = prepare(sql, args)) {
            return statement.executeUpdate();
        }
    }

    long scalar(String sql, Object... args) throws SQLException {
        try (PreparedStatement statement = prepare(sql, args); ResultSet rs = statement.executeQuery()) {
            if (!rs.next()) throw new IllegalArgumentException("대상 데이터가 없습니다.");
            return rs.getLong(1);
        }
    }

    QueryResult query(String sql, Object... args) throws SQLException {
        try (PreparedStatement statement = prepare(sql, args); ResultSet rs = statement.executeQuery()) {
            ResultSetMetaData metadata = rs.getMetaData();
            List<String> columns = new ArrayList<>();
            for (int i = 1; i <= metadata.getColumnCount(); i++) {
                columns.add(metadata.getColumnLabel(i));
            }
            List<List<String>> rows = new ArrayList<>();
            while (rs.next()) {
                List<String> row = new ArrayList<>();
                for (int i = 1; i <= columns.size(); i++) row.add(rs.getString(i));
                rows.add(row);
            }
            return new QueryResult(columns, rows);
        }
    }

    static String error(Exception e) {
        if (e instanceof SQLException) {
            SQLException sql = (SQLException) e;
            switch (sql.getErrorCode()) {
                case 1: return "이미 등록된 아이디 또는 중복 데이터입니다.";
                case 2291: return "참조할 회원·지역·게시글·댓글이 없습니다.";
                case 2292: return "연결된 데이터가 남아 있어 삭제할 수 없습니다.";
                case 2290: return "입력값이 DB 제약조건을 만족하지 않습니다.";
                case 12899: return "입력 내용이 DB 열의 최대 길이를 초과했습니다.";
                case 1017: return "Oracle 사용자 또는 비밀번호를 확인하세요.";
                case 942: return "필요한 테이블이 없습니다. README의 SQL 실행 순서를 확인하세요.";
                case 54: case 30006: return "다른 작업이 해당 데이터를 사용 중입니다. 잠시 후 다시 시도하세요.";
                default: return "DB 오류 " + sql.getErrorCode() + ": " + sql.getMessage();
            }
        }
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    public void close() throws SQLException {
        try { connection.rollback(); } finally { connection.close(); }
    }
}
