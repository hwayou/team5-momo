package kr.ac.knu.team5.momo.community;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SnsService {
    private static final String LIKE_COUNT =
        "(SELECT COUNT(*) FROM SNS_POST_REACTION r WHERE r.post_id = p.post_id AND r.reaction_type = 'LIKE') AS like_count";
    private final Database db;

    public SnsService(Database db) { this.db = db; }

    public static final class User {
        public final long id;
        public final String login;
        public final boolean admin;
        private final Timestamp joinedAt;
        private User(ResultSet row) throws SQLException {
            id = row.getLong("member_id");
            login = row.getString("login_name");
            admin = "ADMIN".equals(row.getString("account_role"));
            joinedAt = row.getTimestamp("joined_at");
        }
    }

    public static final class PostNotFoundException extends IllegalArgumentException {
    public PostNotFoundException() {
        super("게시글이 없습니다.");
    }
}

    public boolean hasAdmin() throws SQLException {
        return db.scalar("SELECT COUNT(*) FROM SNS_ACCOUNT WHERE account_role = 'ADMIN'") > 0;
    }

    public User findRegularMember(String login) throws SQLException {
        String sql = "SELECT member_id, login_name, account_role, joined_at FROM SNS_ACCOUNT JOIN SNS_MEMBER USING (member_id) "
            + "WHERE login_name = ? AND account_role = 'USER'";
        try (PreparedStatement statement = db.prepare(sql, loginName(login));
             ResultSet row = statement.executeQuery()) {
            if (!row.next()) throw new IllegalStateException("지정한 일반 회원이 없습니다.");
            return new User(row);
        }
    }

    private String loginName(String name) {
        String login = name.trim().toLowerCase(Locale.ROOT);
        if (!login.matches("[a-z][a-z0-9_]{2,29}")) {
            throw new IllegalArgumentException("아이디는 영문 소문자로 시작하는 영문·숫자·밑줄 3~30자입니다.");
        }
        return login;
    }

    public User register(String name, char[] password, int region, boolean admin) throws Exception {
        String login = loginName(name);
        Passwords.validate(password);
        String salt = Passwords.salt();
        String hash = Passwords.hash(password, salt, Passwords.ITERATIONS);
        // 가입 트랜잭션이 끝날 때까지 다른 가입이 같은 빈 번호를 선택하지 못하게 한다.
        db.update("LOCK TABLE SNS_MEMBER IN SHARE ROW EXCLUSIVE MODE WAIT 5");
        if (admin && hasAdmin()) {
            throw new IllegalArgumentException("관리자 계정이 이미 있습니다.");
        }
        long id = db.scalar("SELECT NVL(MIN(candidate), 0) FROM "
            + "(SELECT 1 AS candidate FROM dual UNION ALL SELECT member_id + 1 FROM SNS_MEMBER) c "
            + "WHERE candidate <= 99999999 AND NOT EXISTS "
            + "(SELECT 1 FROM SNS_MEMBER m WHERE m.member_id = c.candidate)");
        if (id == 0) throw new IllegalStateException("사용 가능한 회원번호가 없습니다.");
        db.update("INSERT INTO SNS_MEMBER(member_id, region_id, joined_at) VALUES (?, ?, SYSTIMESTAMP)", id, region);
        db.update("INSERT INTO SNS_ACCOUNT(member_id, login_name, password_hash, password_salt, iterations, account_role) "
            + "VALUES (?, ?, ?, ?, ?, ?)", id, login, hash, salt, Passwords.ITERATIONS, admin ? "ADMIN" : "USER");
        try (PreparedStatement s = db.prepare("SELECT member_id, login_name, account_role, joined_at "
                + "FROM SNS_ACCOUNT JOIN SNS_MEMBER USING (member_id) WHERE member_id = ?", id);
             ResultSet row = s.executeQuery()) {
            if (!row.next()) throw new SQLException("등록된 회원을 조회할 수 없습니다.");
            return new User(row);
        }
    }

    public User login(String name, char[] password) throws Exception {
        try (PreparedStatement s = db.prepare("SELECT member_id, login_name, password_hash, password_salt, iterations, "
                + "account_role, joined_at FROM SNS_ACCOUNT JOIN SNS_MEMBER USING (member_id) WHERE login_name = ?", name.trim().toLowerCase(Locale.ROOT));
             ResultSet r = s.executeQuery()) {
            if (r.next() && Passwords.matches(password, r.getString("password_salt"), r.getInt("iterations"),
                    r.getString("password_hash"))) {
                return new User(r);
            }
        }
        throw new IllegalArgumentException("아이디 또는 비밀번호가 올바르지 않습니다.");
    }

    public static final class ExpiredMemberSession extends IllegalStateException {}

    int lockMember(User user) throws SQLException {
        // 재발급된 번호가 이전 회원의 로그인 세션에서 사용되지 않도록 가입 시각도 확인한다.
        try (PreparedStatement s = db.prepare("SELECT region_id FROM SNS_MEMBER "
                + "WHERE member_id = ? AND joined_at = ? FOR UPDATE WAIT 5", user.id, user.joinedAt);
             ResultSet row = s.executeQuery()) {
            if (!row.next()) throw new ExpiredMemberSession();
            return row.getInt("region_id");
        }
    }

    public void changePassword(User user, char[] oldPassword, char[] newPassword) throws Exception {
        lockMember(user);
        login(user.login, oldPassword);
        Passwords.validate(newPassword);
        String salt = Passwords.salt();
        db.update("UPDATE SNS_ACCOUNT SET password_hash = ?, password_salt = ?, iterations = ? WHERE member_id = ?",
            Passwords.hash(newPassword, salt, Passwords.ITERATIONS), salt, Passwords.ITERATIONS, user.id);
    }

    public void changeRegion(User user, int region) throws SQLException {
        lockMember(user);
        db.update("UPDATE SNS_MEMBER SET region_id = ? WHERE member_id = ?", region, user.id);
    }

    public QueryResult regions() throws SQLException {
        return db.query("SELECT region_id, province_name, region_name FROM SNS_REGION ORDER BY region_id");
    }

    public List<FeedPost> feed(User user) throws SQLException {
        return queryFeed(user, null, 0, "", false);
    }

    public List<FeedPost> feedPage(User user, String beforeTime, long beforeId, String search) throws SQLException {
        return queryFeed(user, beforeTime, beforeId, search, true);
    }

    private List<FeedPost> queryFeed(User user, String beforeTime, long beforeId, String search, boolean paged)
            throws SQLException {
        lockMember(user);
        List<Object> args = new ArrayList<>();
        args.add(user.id);
        String sql = "SELECT p.post_id, p.title, p.body, p.author_id, p.region_id, "
            + LIKE_COUNT + ", "
            + "(SELECT COUNT(*) FROM SNS_COMMENT c WHERE c.post_id = p.post_id) AS comment_count, "
            + "(SELECT MIN(a.file_url) KEEP (DENSE_RANK FIRST ORDER BY a.attachment_no) "
            + "FROM SNS_ATTACHMENT a WHERE a.post_id = p.post_id AND a.media_type = 'image') AS photo_url, "
            + "TO_CHAR(p.created_at, 'YYYY-MM-DD HH24:MI:SS') AS created_time, "
            + "TO_CHAR(p.created_at, 'YYYY-MM-DD\"T\"HH24:MI:SS.FF9') AS cursor_time "
            + "FROM SNS_POST p, SNS_MEMBER m WHERE m.member_id = ? AND p.visibility = 'VISIBLE' "
            + "AND (p.region_id = m.region_id OR EXISTS (SELECT 1 FROM SNS_REGION_NEIGHBOR n "
            + "WHERE n.region_id = m.region_id AND n.neighbor_region_id = p.region_id)) ";
        if (!search.isEmpty()) {
            sql += "AND INSTR(LOWER(p.title), LOWER(?)) > 0 ";
            args.add(search);
        }
        if (beforeTime != null) {
            String boundary = "TO_TIMESTAMP(?, 'YYYY-MM-DD\"T\"HH24:MI:SS.FF9')";
            sql += "AND (p.created_at < " + boundary + " OR (p.created_at = " + boundary + " AND p.post_id < ?)) ";
            args.add(beforeTime);
            args.add(beforeTime);
            args.add(beforeId);
        }
        sql += "ORDER BY p.created_at DESC, p.post_id DESC";
        if (paged) sql += " FETCH FIRST 10 ROWS ONLY";
        List<FeedPost> posts = new ArrayList<>();
        try (PreparedStatement statement = db.prepare(sql, args.toArray());
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                posts.add(new FeedPost(rows.getLong("post_id"), rows.getString("title"),
                    rows.getString("body"), rows.getInt("comment_count"), rows.getInt("like_count"),
                    rows.getLong("author_id"), rows.getInt("region_id"), rows.getString("created_time"), rows.getString("photo_url"), rows.getString("cursor_time")));
            }
        }
        return posts;
    }

    private void lockAndCheckPost(User user, long post, boolean own) throws SQLException {
        try (PreparedStatement s = db.prepare("SELECT author_id, region_id, visibility FROM SNS_POST WHERE post_id = ? FOR UPDATE WAIT 5", post); ResultSet r = s.executeQuery()) {
            if (!r.next()) throw new PostNotFoundException();
            long author = r.getLong("author_id");
            int region = r.getInt("region_id");
            if (own) {
                if (author != user.id && !user.admin) throw new PostPermissionException();
            } else if (author != user.id && !user.admin) {
                if (!"VISIBLE".equals(r.getString("visibility")) || db.scalar(
                    "SELECT COUNT(*) FROM SNS_MEMBER m WHERE m.member_id = ? AND (m.region_id = ? OR EXISTS "
                    + "(SELECT 1 FROM SNS_REGION_NEIGHBOR n WHERE n.region_id = m.region_id AND n.neighbor_region_id = ?))",
                    user.id, region, region) == 0) throw new IllegalArgumentException("조회할 수 없는 게시글입니다.");
            }
        }
    }

    public PostDetail detail(User user, long post) throws SQLException {
        lockMember(user);
        lockAndCheckPost(user, post, false);
        QueryResult postRow = db.query("SELECT p.post_id, p.author_id, p.region_id, p.title, p.body, p.visibility, p.created_at, p.updated_at, "
            + LIKE_COUNT + ", (SELECT r.reaction_type FROM SNS_POST_REACTION r "
            + "WHERE r.post_id = p.post_id AND r.member_id = ?) AS my_reaction FROM SNS_POST p WHERE p.post_id = ?", user.id, post);
        QueryResult attachments = db.query("SELECT attachment_no, media_type, file_url FROM SNS_ATTACHMENT WHERE post_id = ? ORDER BY attachment_no", post);
        QueryResult comments = db.query("SELECT comment_id, parent_comment_id, author_id, body, created_at FROM SNS_COMMENT "
            + "WHERE post_id = ? ORDER BY NVL(parent_comment_id, comment_id), "
            + "CASE WHEN parent_comment_id IS NULL THEN 0 ELSE 1 END, comment_id", post);
        return new PostDetail(postRow, attachments, comments);
    }

    public long createPost(User user, String title, String body, String url, String media) throws SQLException {
        int region = lockMember(user);
        requireText(title, 200);
        requireText(body, 2000);
        long id = db.scalar("SELECT SNS_POST_SEQ.NEXTVAL FROM dual");
        db.update("INSERT INTO SNS_POST(post_id, author_id, region_id, title, body, visibility, created_at, updated_at) "
            + "VALUES (?, ?, ?, ?, ?, 'VISIBLE', SYSTIMESTAMP, SYSTIMESTAMP)", id, user.id, region, title, body);
        if (url != null && !url.isEmpty()) insertAttachment(id, 1, url, media);
        return id;
    }

    public static final class PostPermissionException extends IllegalArgumentException {
        private PostPermissionException() {
            super("작성자 또는 관리자만 변경할 수 있습니다.");
        }
    }

    public void editPost(User user, long post, String title, String body, boolean visible) throws SQLException {
        lockMember(user);
        lockAndCheckPost(user, post, true);
        requireText(title, 200);
        requireText(body, 2000);
        db.update("UPDATE SNS_POST SET title = ?, body = ?, visibility = ?, "
            + "updated_at = GREATEST(CAST(SYSTIMESTAMP AS TIMESTAMP), created_at) WHERE post_id = ?",
            title, body, visible ? "VISIBLE" : "HIDDEN", post);
    }

    public void deletePost(User user, long post) throws SQLException {
        lockMember(user);
        lockAndCheckPost(user, post, true);
        db.update("DELETE FROM SNS_POST WHERE post_id = ?", post);
    }

    public long comment(User user, long post, long parent, String body) throws SQLException {
        lockMember(user);
        lockAndCheckPost(user, post, false);
        requireText(body, 1000);
        if (parent != 0 && db.scalar("SELECT COUNT(*) FROM SNS_COMMENT WHERE comment_id = ? "
                + "AND post_id = ? AND parent_comment_id IS NULL", parent, post) != 1) {
            throw new IllegalArgumentException("같은 게시글의 최상위 댓글에만 답글을 달 수 있습니다.");
        }
        long id = db.scalar("SELECT SNS_COMMENT_SEQ.NEXTVAL FROM dual");
        db.update("INSERT INTO SNS_COMMENT(comment_id, post_id, author_id, parent_comment_id, body, created_at, updated_at) "
            + "VALUES (?, ?, ?, ?, ?, SYSTIMESTAMP, SYSTIMESTAMP)", id, post, user.id, parent == 0 ? null : parent, body);
        return id;
    }

    public void deleteComment(User user, long comment) throws SQLException {
        lockMember(user);
        long post = db.scalar("SELECT post_id FROM SNS_COMMENT WHERE comment_id = ?", comment);
        // 댓글 추가와 삭제가 동일한 게시글 잠금을 사용한다.
        db.scalar("SELECT post_id FROM SNS_POST WHERE post_id = ? FOR UPDATE WAIT 5", post);
        int changed = db.update("DELETE FROM SNS_COMMENT WHERE comment_id = ? AND (author_id = ? OR ? = 1)",
            comment, user.id, user.admin ? 1 : 0);
        if (changed == 0) throw new IllegalArgumentException("댓글이 없거나 삭제 권한이 없습니다.");
    }

    public void react(User user, long post, String type) throws SQLException {
        lockMember(user);
        if ("CANCEL".equals(type)) {
            db.update("DELETE FROM SNS_POST_REACTION WHERE member_id = ? AND post_id = ?", user.id, post);
            return;
        }
        if (!"LIKE".equals(type) && !"DISLIKE".equals(type)) throw new IllegalArgumentException("잘못된 반응입니다.");
        lockAndCheckPost(user, post, false);
        int changed = db.update("UPDATE SNS_POST_REACTION SET reaction_type = ?, reacted_at = SYSTIMESTAMP "
            + "WHERE member_id = ? AND post_id = ?", type, user.id, post);
        if (changed == 0) db.update("INSERT INTO SNS_POST_REACTION(member_id, post_id, reaction_type, reacted_at) "
            + "VALUES (?, ?, ?, SYSTIMESTAMP)", user.id, post, type);
    }

    public void save(User user, long post, boolean saved) throws SQLException {
        lockMember(user);
        if (!saved) {
            db.update("DELETE FROM SNS_POST_SAVE WHERE member_id = ? AND post_id = ?", user.id, post);
            return;
        }
        lockAndCheckPost(user, post, false);
        if (db.scalar("SELECT COUNT(*) FROM SNS_POST_SAVE WHERE member_id = ? AND post_id = ?", user.id, post) == 0) {
            db.update("INSERT INTO SNS_POST_SAVE(member_id, post_id, saved_at) VALUES (?, ?, SYSTIMESTAMP)", user.id, post);
        }
    }

    private void insertAttachment(long post, int number, String url, String media) throws SQLException {
        requireText(url, 500);
        if (!url.matches("https?://[^\\s]+")) throw new IllegalArgumentException("첨부 URL은 http:// 또는 https://로 시작해야 합니다.");
        if (!"image".equals(media) && !"video".equals(media)) throw new IllegalArgumentException("첨부 유형은 image 또는 video입니다.");
        db.update("INSERT INTO SNS_ATTACHMENT(post_id, attachment_no, file_url, media_type, uploaded_at) "
            + "VALUES (?, ?, ?, ?, SYSTIMESTAMP)", post, number, url, media);
    }

    public void addAttachment(User user, long post, String url, String media) throws SQLException {
        lockMember(user);
        lockAndCheckPost(user, post, true);
        int next = (int) db.scalar("SELECT NVL(MAX(attachment_no), 0) + 1 FROM SNS_ATTACHMENT WHERE post_id = ?", post);
        if (next > 9999) throw new IllegalArgumentException("첨부번호 범위를 초과했습니다.");
        insertAttachment(post, next, url, media);
    }

    public void removeAttachment(User user, long post, int number) throws SQLException {
        lockMember(user);
        lockAndCheckPost(user, post, true);
        if (db.update("DELETE FROM SNS_ATTACHMENT WHERE post_id = ? AND attachment_no = ?", post, number) == 0) {
            throw new IllegalArgumentException("첨부파일이 없습니다.");
        }
    }

    public MyActivity activity(User user) throws SQLException {
        lockMember(user);
        QueryResult profile = db.query("SELECT m.member_id, a.login_name, a.account_role, m.region_id, m.joined_at "
            + "FROM SNS_MEMBER m, SNS_ACCOUNT a WHERE m.member_id = a.member_id AND m.member_id = ?", user.id);
        QueryResult posts = db.query("SELECT post_id, title, region_id, visibility, created_at FROM SNS_POST WHERE author_id = ? ORDER BY post_id DESC", user.id);
        QueryResult comments = db.query("SELECT comment_id, post_id, parent_comment_id, body FROM SNS_COMMENT WHERE author_id = ? ORDER BY comment_id DESC", user.id);
        QueryResult savedPosts = db.query("SELECT p.post_id, p.title FROM SNS_POST p, SNS_POST_SAVE s, SNS_MEMBER m "
            + "WHERE s.member_id = ? AND m.member_id = s.member_id AND p.post_id = s.post_id "
            + "AND p.visibility = 'VISIBLE' AND (p.region_id = m.region_id OR EXISTS "
            + "(SELECT 1 FROM SNS_REGION_NEIGHBOR n WHERE n.region_id = m.region_id "
            + "AND n.neighbor_region_id = p.region_id)) ORDER BY s.saved_at DESC", user.id);
        return new MyActivity(profile, posts, comments, savedPosts);
    }

    public void withdraw(User user, char[] password) throws Exception {
        lockMember(user);
        login(user.login, password);
        if (user.admin) throw new IllegalArgumentException("관리자 계정은 탈퇴할 수 없습니다.");
        db.update("DELETE FROM SNS_POST WHERE author_id = ?", user.id);
        db.update("DELETE FROM SNS_COMMENT WHERE author_id = ?", user.id);
        db.update("DELETE FROM SNS_POST_REACTION WHERE member_id = ?", user.id);
        db.update("DELETE FROM SNS_POST_SAVE WHERE member_id = ?", user.id);
        db.update("DELETE FROM SNS_ACCOUNT WHERE member_id = ?", user.id);
        db.update("DELETE FROM SNS_MEMBER WHERE member_id = ?", user.id);
    }

    public QueryResult members(User user) throws SQLException {
        requireAdmin(user);
        return db.query("SELECT m.member_id, m.region_id, a.login_name, a.account_role FROM SNS_MEMBER m "
            + "LEFT JOIN SNS_ACCOUNT a ON a.member_id = m.member_id ORDER BY m.member_id");
    }

    public static void requireAdmin(User user) {
        if (!user.admin) throw new IllegalArgumentException("관리자 전용 메뉴입니다.");
    }

    private static void requireText(String value, int max) {
        if (value == null || value.trim().isEmpty() || value.codePointCount(0, value.length()) > max) {
            throw new IllegalArgumentException("내용은 1~" + max + "자로 입력하세요.");
        }
    }
}
// 동시성 제어 구현 완료
