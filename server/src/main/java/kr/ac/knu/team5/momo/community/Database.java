package kr.ac.knu.team5.momo.community;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public final class Database implements AutoCloseable {
    private final Connection connection;

    public Database(Connection connection) throws SQLException {
        this.connection = connection;
        connection.setAutoCommit(false);
    }

    public void commit() throws SQLException { connection.commit(); }

    public void rollback() throws SQLException { connection.rollback(); }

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

    public static String error(Exception e) {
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
