-- :p_ 변수에 조회 조건을 입력한다.

-- 1. Selection + Projection. p_since: YYYY-MM-DD (예: 2026-10-01)
SELECT post_id, title, TO_CHAR(created_at, 'YYYY-MM-DD HH24:MI:SS') AS created_time
FROM SNS_POST
WHERE visibility = 'VISIBLE'
  AND created_at >= TO_DATE(:p_since, 'YYYY-MM-DD')
ORDER BY created_at DESC, post_id DESC;

-- 2. Multi-way WHERE join. p_region: 지역 ID (예: 101)
SELECT p.post_id, p.title, m.member_id AS author_id, r.region_name
FROM SNS_POST p, SNS_MEMBER m, SNS_REGION r
WHERE p.author_id = m.member_id
  AND p.region_id = r.region_id
  AND p.visibility = 'VISIBLE'
  AND r.region_id = :p_region
ORDER BY p.post_id;

-- 3. Aggregation + join + GROUP BY. p_min: 최소 댓글 수 (예: 1)
SELECT r.region_id, r.region_name, COUNT(c.comment_id) AS comment_count
FROM SNS_REGION r, SNS_POST p, SNS_COMMENT c
WHERE r.region_id = p.region_id
  AND p.post_id = c.post_id
  AND p.visibility = 'VISIBLE'
GROUP BY r.region_id, r.region_name
HAVING COUNT(c.comment_id) >= :p_min
ORDER BY r.region_id;

-- 4. Correlated subquery. p_region: 0이면 전체 지역
SELECT p.region_id, p.post_id, p.title,
       TO_CHAR(p.created_at, 'YYYY-MM-DD HH24:MI:SS') AS created_time
FROM SNS_POST p
WHERE p.visibility = 'VISIBLE'
  AND (:p_region = 0 OR p.region_id = :p_region)
  AND p.created_at = (
      SELECT MAX(p2.created_at) FROM SNS_POST p2
      WHERE p2.region_id = p.region_id AND p2.visibility = 'VISIBLE'
  )
ORDER BY p.region_id, p.post_id;

-- 5. EXISTS subquery. p_media: image 또는 video
SELECT p.post_id, p.title
FROM SNS_POST p
WHERE p.visibility = 'VISIBLE'
  AND EXISTS (
      SELECT 1 FROM SNS_ATTACHMENT a
      WHERE a.post_id = p.post_id AND a.media_type = :p_media
  )
ORDER BY p.post_id;

-- 6. IN predicate. p_member: 회원 ID (샘플 데이터 예: 1)
SELECT p.post_id, p.title, p.region_id
FROM SNS_POST p
WHERE p.visibility = 'VISIBLE'
  AND p.post_id IN (SELECT s.post_id FROM SNS_POST_SAVE s WHERE s.member_id = :p_member)
ORDER BY p.post_id;

-- 7. Inline view. p_min: 최소 공감 수 (예: 3)
SELECT p.post_id, p.title, v.like_count
FROM SNS_POST p,
     (SELECT post_id, COUNT(*) AS like_count FROM SNS_POST_REACTION
      WHERE reaction_type = 'LIKE' GROUP BY post_id) v
WHERE p.post_id = v.post_id
  AND p.visibility = 'VISIBLE'
  AND v.like_count >= :p_min
ORDER BY v.like_count DESC, p.post_id;

-- 8. Multi-way WHERE join + ORDER BY. p_region: 기준 지역 (예: 101)
SELECT p.post_id, p.title, m.member_id AS author_id, r.region_name,
       TO_CHAR(p.created_at, 'YYYY-MM-DD HH24:MI:SS') AS created_time
FROM SNS_POST p, SNS_MEMBER m, SNS_REGION r, SNS_REGION_NEIGHBOR n
WHERE p.author_id = m.member_id
  AND p.region_id = r.region_id
  AND n.neighbor_region_id = r.region_id
  AND n.region_id = :p_region
  AND p.visibility = 'VISIBLE'
ORDER BY p.created_at DESC, p.post_id DESC;

-- 9. Aggregation + join + GROUP BY + ORDER BY. p_since: 게시글 작성 시작일
SELECT r.region_id, r.region_name, COUNT(pr.member_id) AS like_count
FROM SNS_REGION r, SNS_POST p, SNS_POST_REACTION pr
WHERE r.region_id = p.region_id
  AND p.post_id = pr.post_id
  AND p.visibility = 'VISIBLE'
  AND pr.reaction_type = 'LIKE'
  AND p.created_at >= TO_DATE(:p_since, 'YYYY-MM-DD')
GROUP BY r.region_id, r.region_name
ORDER BY like_count DESC, r.region_id ASC;

-- 10. Set operation (MINUS). p_region: 0이면 전체 회원
SELECT member_id FROM SNS_MEMBER
WHERE (:p_region = 0 OR region_id = :p_region)
MINUS
SELECT author_id FROM SNS_POST
ORDER BY member_id;
