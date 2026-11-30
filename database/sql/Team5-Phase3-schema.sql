CREATE SEQUENCE SNS_POST_SEQ START WITH 1000001 MAXVALUE 99999999 NOCYCLE;
CREATE SEQUENCE SNS_COMMENT_SEQ START WITH 1000001 MAXVALUE 99999999 NOCYCLE;

CREATE TABLE SNS_ACCOUNT (
    member_id     NUMBER(8) NOT NULL,
    login_name    VARCHAR2(30 CHAR) NOT NULL,
    password_hash VARCHAR2(64 CHAR) NOT NULL,
    password_salt VARCHAR2(32 CHAR) NOT NULL,
    iterations    NUMBER(7) NOT NULL,
    account_role  VARCHAR2(5 CHAR) DEFAULT 'USER' NOT NULL,
    CONSTRAINT sns_account_pk PRIMARY KEY (member_id),
    CONSTRAINT sns_account_login_uq UNIQUE (login_name),
    CONSTRAINT sns_account_member_fk FOREIGN KEY (member_id)
        REFERENCES SNS_MEMBER(member_id),
    CONSTRAINT sns_account_role_ck CHECK (account_role IN ('USER','ADMIN')),
    CONSTRAINT sns_account_iter_ck CHECK (iterations >= 10000)
);
