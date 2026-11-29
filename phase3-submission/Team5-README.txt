Team 5 — Phase 3: 로컬 SNS

제작 환경: Windows 11, JDK 21.0.6, Oracle Database 19c 19.3.

실행 방법
1. SQL Developer에서 사용할 DB 계정에 접속한다.
   빈 계정이면 sql/Team5-Phase2-1.sql → Team5-Phase2-2.sql을 F5로 실행한다.
   이어서 sql/Team5-Phase3-schema.sql을 한 번 실행한다. 기존 Phase 2 계정은 이 파일만 실행한다.
   계정에는 CREATE SESSION, CREATE TABLE, CREATE SEQUENCE 권한과 저장 공간이 필요하다.
2. db.properties.example을 db.properties로 복사해 DB 접속 정보를 수정한다.
3. Team5-Phase3 폴더에서 run.bat를 실행한다(java와 javac가 PATH에 있어야 함).
   첫 실행에서는 안내에 따라 관리자 계정을 등록한다. 이후 로그인해 이용한다.
   일반 회원은 시작 메뉴에서 가입한다.

기능
메뉴 번호를 입력해 지역별 글 조회, 게시글·댓글·첨부 URL 관리, 반응·저장,
회원 정보 변경·탈퇴 기능을 이용한다. 조회 쿼리 10종은 관리자 메뉴 16에서 실행한다.

쿼리 변경 내역
기존 10개 유형을 유지했다. 수정 SQL은 sql/Team5-Phase3-query.sql에 있다.
1: 시작일 입력 / 2: 지역 ID 입력 / 3: 최소 댓글 수 조건 추가
4: 지역 선택 조건 추가 / 5: 첨부 유형 입력 / 6: 회원 ID 입력
7: 최소 공감 수 입력 / 8: 기준 지역 ID 입력 / 9: 게시글 작성 시작일 조건 추가
10: 회원의 지역 조건 추가. 일부 쿼리에 출력 순서를 정하는 ORDER BY도 추가했다.
SNS_ACCOUNT 테이블과 회원·게시글·댓글 ID 발급용 시퀀스를 추가했다.

유의 사항
샘플 데이터는 2026년 10월 기준이다. 첨부는 파일 대신 URL만 등록한다.
글·댓글 삭제나 회원 탈퇴 시 연결된 댓글·답글 등도 함께 삭제된다.
