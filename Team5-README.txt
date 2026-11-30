README

# 실행 및 사용 방법
1. Windows에 Git과 JDK 21을 설치하고, 접속 가능한 Oracle DB에 프로젝트용 빈 스키마를 준비한다. 해당 계정에는 접속 권한, 테이블·시퀀스 생성 권한, 테이블스페이스 할당량이 필요하다.

2. SQL Developer에서 준비한 Oracle 계정으로 접속한다.
   1. Team5-Phase2-1.sql       기본 테이블 생성
   2. Team5-Phase2-2.sql       시연 데이터 입력
   3. Team5-Phase3-schema.sql  로그인 계정 테이블과 시퀀스 생성

3. PowerShell에서 서버를 실행한다. JDBC 주소는 SQL Developer에서 사용하는 호스트, 포트, 서비스명으로 구성한다. 주소 형식은 jdbc:oracle:thin:@//<호스트>:<포트>/<서비스명> 이다.
   cd server
   $env:ORACLE_URL = Read-Host 'Oracle JDBC 주소 입력'
   $dbLogin = Get-Credential -Message 'Oracle 계정 입력'
   $env:ORACLE_USER = $dbLogin.UserName
   $env:ORACLE_PASSWORD = $dbLogin.GetNetworkCredential().Password
   .\mvnw.cmd spring-boot:run

4. 서버가 시작되면 브라우저에서 http://localhost:8080/ 을 열고 회원가입 후 로그인한다.

# 기능 설명
각 항목의 화살표는 HTTP 요청을 받는 컨트롤러 메서드에서 실제 처리를 담당하는 메서드로 이어지는 호출을 나타낸다.

게시글과 피드
1. 게시글 작성 (POST /posts) — 제목과 본문을 저장하고 새 게시글 번호를 반환한다. PostController.create() → SnsService.createPost()
2. 지역 피드 조회 (GET /feed) — 활동 지역과 인접 지역의 글을 본문 미리보기·사진·댓글 수와 함께 10개씩 조회한다. 다음 페이지도 같은 경로로 요청한다. FeedController.feed() → SnsService.feedPage()
3. 게시글 상세 조회 (GET /posts/{id}) — 선택한 글의 본문, 첨부파일, 댓글을 함께 조회한다. PostController.detail() → SnsService.detail()
4. 게시글 수정 (PUT /posts/{id}) — 제목, 본문, 공개 여부를 변경한다. PostController.edit() → SnsService.editPost()
5. 게시글 삭제 (DELETE /posts/{id}) — 지정한 게시글을 삭제한다. PostController.delete() → SnsService.deletePost()
6. 첨부파일 추가 (POST /posts/{postId}/attachments) — 게시글에 미디어 주소와 유형을 등록한다. PostController.addAttachment() → SnsService.addAttachment()
7. 첨부파일 삭제 (DELETE /posts/{postId}/attachments/{attachmentNo}) — 지정한 번호의 첨부파일을 글에서 제거한다. PostController.removeAttachment() → SnsService.removeAttachment()
8. 게시글 반응 (PUT /posts/{postId}/reaction) — 좋아요·싫어요를 등록하거나 취소한다. PostController.react() → SnsService.react()
9. 게시글 저장 (PUT /posts/{postId}/save) — 내 저장 목록에 글을 추가하거나 목록에서 제거한다. PostController.save() → SnsService.save()

댓글
10. 댓글·답글 작성 (POST /posts/{postId}/comments) — 댓글을 등록하고 새 댓글 번호를 반환한다. 부모 댓글을 지정하면 답글로 등록한다. CommentController.create() → SnsService.comment()
11. 댓글 삭제 (DELETE /comments/{commentId}) — 지정한 댓글을 삭제한다. CommentController.delete() → SnsService.deleteComment()

회원과 로그인
12. 지역 목록 조회 (GET /regions) — 활동 지역을 선택할 수 있도록 지역 목록을 반환한다. RegionController.regions() → SnsService.regions()
13. 회원가입 (POST /members) — 아이디, 비밀번호, 활동 지역으로 일반 회원을 등록한다. MemberController.register() → SnsService.register()
14. 로그인 화면 열기 (GET /login) — LoginController.form()이 브라우저를 Flutter 웹 화면으로 이동시킨다.
15. 로그인 (POST /login) — 아이디와 비밀번호를 확인하고 로그인한 회원을 세션에 기록한다. LoginController.login() → SnsService.login()
16. 로그아웃 (POST /logout) — LoginController.logout()이 현재 세션을 종료한다.
17. 내 활동 조회 (GET /me/activity) — 내 프로필, 작성한 글과 댓글, 저장한 글을 조회한다. MyActivityController.activity() → SnsService.activity()
18. 활동 지역 변경 (PUT /me/region) — 회원의 활동 지역을 변경한다. MemberController.changeRegion() → SnsService.changeRegion()
19. 비밀번호 변경 (PUT /me/password) — 현재 비밀번호를 확인하고 새 비밀번호를 설정한다. MemberController.changePassword() → SnsService.changePassword()
20. 회원탈퇴 (DELETE /me) — 비밀번호를 확인한 뒤 회원을 삭제하고 세션을 종료한다. MemberController.withdraw() → SnsService.withdraw()

관리자
21. 회원 목록 조회 (GET /admin/members) — 관리자가 등록된 회원 목록을 조회한다. AdminController.members() → SnsService.members()
22. 보고서 목록 조회 (GET /admin/reports) — AdminController.reports()가 Queries.TITLES에 정의된 보고서 10종의 제목을 반환한다.
23. 보고서 실행 (GET /admin/reports/{id}) — 보고서 번호와 조회 조건(value)에 해당하는 결과를 반환한다. AdminController.report() → Queries.run()

# 응용 제작 환경
1. 웹 UI는 개인 프로젝트 momo의 Flutter 프로토타입을 이식했다.
2. 백엔드 서버는 Java 21과 Spring Boot 4.2.0으로 구현했다.
3. DB는 Phase 2의 Oracle 스키마를 사용한다.
4. Phase 3의 JDBC 코드를 재사용해 웹 요청으로 같은 기능을 호출하도록 연결했다.

# 앱에 대해 알아야 할 내용
1. 시연 데이터를 확인하려면 회원가입 시 활동 지역으로 대구 산격1동을 선택한다.
2. 관리자 기능을 사용하려면 최초 관리자 계정을 등록한다. database/db.properties.example을 같은 폴더에 db.properties로 복사하고 db.url을 서버와 같은 JDBC 주소로 설정한다. database/run.bat를 실행해 같은 Oracle 계정으로 접속한 뒤 안내에 따라 관리자 아이디와 비밀번호를 등록한다. 웹에서는 이때 등록한 관리자 계정으로 로그인한다.

# 데모 동영상 링크
[YouTube 영상 업로드 후 링크 입력]
