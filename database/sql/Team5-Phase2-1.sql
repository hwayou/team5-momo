CREATE TABLE SNS_REGION (
    region_id           NUMBER(6)     NOT NULL,
    province_name       VARCHAR2(30 CHAR) NOT NULL,
    parent_region_code  VARCHAR2(10 CHAR) NOT NULL,
    region_name         VARCHAR2(60 CHAR) NOT NULL,
    CONSTRAINT sns_region_pk PRIMARY KEY (region_id),
    CONSTRAINT sns_region_id_ck CHECK (region_id > 0),
    CONSTRAINT sns_region_name_uq UNIQUE
        (province_name, parent_region_code, region_name)
);

CREATE TABLE SNS_MEMBER (
    member_id NUMBER(8) NOT NULL,
    region_id NUMBER(6) NOT NULL,
    joined_at TIMESTAMP NOT NULL,
    CONSTRAINT sns_member_pk PRIMARY KEY (member_id),
    CONSTRAINT sns_member_id_ck CHECK (member_id > 0),
    CONSTRAINT sns_member_region_fk FOREIGN KEY (region_id)
        REFERENCES SNS_REGION(region_id)
);

CREATE TABLE SNS_POST (
    post_id    NUMBER(8) NOT NULL,
    author_id  NUMBER(8) NOT NULL,
    region_id  NUMBER(6) NOT NULL,
    title      VARCHAR2(200 CHAR) NOT NULL,
    body       VARCHAR2(2000 CHAR) NOT NULL,
    visibility VARCHAR2(8 CHAR) DEFAULT 'VISIBLE' NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT sns_post_pk PRIMARY KEY (post_id),
    CONSTRAINT sns_post_id_ck CHECK (post_id > 0),
    CONSTRAINT sns_post_author_fk FOREIGN KEY (author_id)
        REFERENCES SNS_MEMBER(member_id),
    CONSTRAINT sns_post_region_fk FOREIGN KEY (region_id)
        REFERENCES SNS_REGION(region_id),
    CONSTRAINT sns_post_visibility_ck CHECK (visibility IN ('VISIBLE','HIDDEN')),
    CONSTRAINT sns_post_time_ck CHECK (updated_at >= created_at)
);

CREATE TABLE SNS_COMMENT (
    comment_id        NUMBER(8) NOT NULL,
    post_id           NUMBER(8) NOT NULL,
    author_id         NUMBER(8) NOT NULL,
    parent_comment_id NUMBER(8),
    body              VARCHAR2(1000 CHAR) NOT NULL,
    created_at        TIMESTAMP NOT NULL,
    updated_at        TIMESTAMP NOT NULL,
    CONSTRAINT sns_comment_pk PRIMARY KEY (comment_id),
    CONSTRAINT sns_comment_id_ck CHECK (comment_id > 0),
    CONSTRAINT sns_comment_post_uq UNIQUE (comment_id, post_id),
    CONSTRAINT sns_comment_post_fk FOREIGN KEY (post_id)
        REFERENCES SNS_POST(post_id) ON DELETE CASCADE,
    CONSTRAINT sns_comment_author_fk FOREIGN KEY (author_id)
        REFERENCES SNS_MEMBER(member_id),
    CONSTRAINT sns_comment_parent_fk FOREIGN KEY (parent_comment_id, post_id)
        REFERENCES SNS_COMMENT(comment_id, post_id) ON DELETE CASCADE,
    CONSTRAINT sns_comment_self_ck CHECK
        (parent_comment_id IS NULL OR parent_comment_id <> comment_id),
    CONSTRAINT sns_comment_time_ck CHECK (updated_at >= created_at)
);

CREATE TABLE SNS_ATTACHMENT (
    post_id       NUMBER(8) NOT NULL,
    attachment_no NUMBER(4) NOT NULL,
    file_url      VARCHAR2(500 CHAR) NOT NULL,
    media_type    VARCHAR2(5 CHAR) NOT NULL,
    uploaded_at   TIMESTAMP NOT NULL,
    CONSTRAINT sns_attachment_pk PRIMARY KEY (post_id, attachment_no),
    CONSTRAINT sns_attachment_post_fk FOREIGN KEY (post_id)
        REFERENCES SNS_POST(post_id) ON DELETE CASCADE,
    CONSTRAINT sns_attachment_no_ck CHECK (attachment_no > 0),
    CONSTRAINT sns_attachment_type_ck CHECK (media_type IN ('image','video'))
);

CREATE TABLE SNS_POST_REACTION (
    member_id     NUMBER(8) NOT NULL,
    post_id       NUMBER(8) NOT NULL,
    reaction_type VARCHAR2(7 CHAR) NOT NULL,
    reacted_at    TIMESTAMP NOT NULL,
    CONSTRAINT sns_reaction_pk PRIMARY KEY (member_id, post_id),
    CONSTRAINT sns_reaction_member_fk FOREIGN KEY (member_id)
        REFERENCES SNS_MEMBER(member_id),
    CONSTRAINT sns_reaction_post_fk FOREIGN KEY (post_id)
        REFERENCES SNS_POST(post_id) ON DELETE CASCADE,
    CONSTRAINT sns_reaction_type_ck CHECK (reaction_type IN ('LIKE','DISLIKE'))
);

CREATE TABLE SNS_POST_SAVE (
    member_id NUMBER(8) NOT NULL,
    post_id   NUMBER(8) NOT NULL,
    saved_at  TIMESTAMP NOT NULL,
    CONSTRAINT sns_save_pk PRIMARY KEY (member_id, post_id),
    CONSTRAINT sns_save_member_fk FOREIGN KEY (member_id)
        REFERENCES SNS_MEMBER(member_id),
    CONSTRAINT sns_save_post_fk FOREIGN KEY (post_id)
        REFERENCES SNS_POST(post_id) ON DELETE CASCADE
);

CREATE TABLE SNS_REGION_NEIGHBOR (
    region_id          NUMBER(6) NOT NULL,
    neighbor_region_id NUMBER(6) NOT NULL,
    CONSTRAINT sns_neighbor_pk PRIMARY KEY (region_id, neighbor_region_id),
    CONSTRAINT sns_neighbor_source_fk FOREIGN KEY (region_id)
        REFERENCES SNS_REGION(region_id),
    CONSTRAINT sns_neighbor_target_fk FOREIGN KEY (neighbor_region_id)
        REFERENCES SNS_REGION(region_id),
    CONSTRAINT sns_neighbor_self_ck CHECK (region_id <> neighbor_region_id)
);
