package kr.ac.knu.team5.momo.community;

import java.sql.SQLException;
import java.util.List;

public final class Queries {
    public static final List<String> TITLES = List.of("날짜 이후 공개 글", "지역별 게시글과 작성자", "지역별 댓글 수",
        "지역별 최신 글", "첨부 유형별 게시글", "회원 저장 목록", "최소 공감 수 이상 게시글",
        "이웃 지역 최신 글", "지역별 공감 순위", "글을 작성하지 않은 회원");

    static final String[] SQL = {
        "SELECT post_id, title, TO_CHAR(created_at, 'YYYY-MM-DD HH24:MI:SS') AS created_time FROM " +
        "SNS_POST WHERE visibility = 'VISIBLE' AND created_at >= TO_DATE(?, 'YYYY-MM-DD') ORDER BY " +
        "created_at DESC, post_id DESC",

        "SELECT p.post_id, p.title, m.member_id AS author_id, r.region_name FROM SNS_POST p, " +
        "SNS_MEMBER m, SNS_REGION r WHERE p.author_id = m.member_id AND p.region_id = r.region_id AND " +
        "p.visibility = 'VISIBLE' AND r.region_id = ? ORDER BY p.post_id",

        "SELECT r.region_id, r.region_name, COUNT(c.comment_id) AS comment_count FROM SNS_REGION r, " +
        "SNS_POST p, SNS_COMMENT c WHERE r.region_id = p.region_id AND p.post_id = c.post_id AND " +
        "p.visibility = 'VISIBLE' GROUP BY r.region_id, r.region_name HAVING COUNT(c.comment_id) >= ? " +
        "ORDER BY r.region_id",

        "SELECT p.region_id, p.post_id, p.title, TO_CHAR(p.created_at, 'YYYY-MM-DD HH24:MI:SS') AS " +
        "created_time FROM SNS_POST p WHERE p.visibility = 'VISIBLE' AND (? = 0 OR p.region_id = ?) " +
        "AND p.created_at = ( SELECT MAX(p2.created_at) FROM SNS_POST p2 WHERE p2.region_id = " +
        "p.region_id AND p2.visibility = 'VISIBLE' ) ORDER BY p.region_id, p.post_id",

        "SELECT p.post_id, p.title FROM SNS_POST p WHERE p.visibility = 'VISIBLE' AND EXISTS ( SELECT " +
        "1 FROM SNS_ATTACHMENT a WHERE a.post_id = p.post_id AND a.media_type = ? ) ORDER BY p.post_id",

        "SELECT p.post_id, p.title, p.region_id FROM SNS_POST p WHERE p.visibility = 'VISIBLE' AND " +
        "p.post_id IN (SELECT s.post_id FROM SNS_POST_SAVE s WHERE s.member_id = ?) ORDER BY p.post_id",

        "SELECT p.post_id, p.title, v.like_count FROM SNS_POST p, (SELECT post_id, COUNT(*) AS " +
        "like_count FROM SNS_POST_REACTION WHERE reaction_type = 'LIKE' GROUP BY post_id) v WHERE " +
        "p.post_id = v.post_id AND p.visibility = 'VISIBLE' AND v.like_count >= ? ORDER BY " +
        "v.like_count DESC, p.post_id",

        "SELECT p.post_id, p.title, m.member_id AS author_id, r.region_name, TO_CHAR(p.created_at, " +
        "'YYYY-MM-DD HH24:MI:SS') AS created_time FROM SNS_POST p, SNS_MEMBER m, SNS_REGION r, " +
        "SNS_REGION_NEIGHBOR n WHERE p.author_id = m.member_id AND p.region_id = r.region_id AND " +
        "n.neighbor_region_id = r.region_id AND n.region_id = ? AND p.visibility = 'VISIBLE' ORDER BY " +
        "p.created_at DESC, p.post_id DESC",

        "SELECT r.region_id, r.region_name, COUNT(pr.member_id) AS like_count FROM SNS_REGION r, " +
        "SNS_POST p, SNS_POST_REACTION pr WHERE r.region_id = p.region_id AND p.post_id = pr.post_id " +
        "AND p.visibility = 'VISIBLE' AND pr.reaction_type = 'LIKE' AND p.created_at >= TO_DATE(?, " +
        "'YYYY-MM-DD') GROUP BY r.region_id, r.region_name ORDER BY like_count DESC, r.region_id ASC",

        "SELECT member_id FROM SNS_MEMBER WHERE (? = 0 OR region_id = ?) MINUS SELECT author_id FROM " +
        "SNS_POST ORDER BY member_id",
    };

    public static QueryResult run(Database db, int id, Object value) throws SQLException {
        if (id < 1 || id > SQL.length) throw new IllegalArgumentException("조회 번호는 1~10입니다.");
        if (id == 4 || id == 10) return db.query(SQL[id - 1], value, value);
        return db.query(SQL[id - 1], value);
    }
}
