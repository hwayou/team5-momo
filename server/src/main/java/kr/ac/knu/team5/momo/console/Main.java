package kr.ac.knu.team5.momo.console;

import kr.ac.knu.team5.momo.community.*;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.Properties;
import java.util.Arrays;
import java.util.NoSuchElementException;

public final class Main {
    private final Database db;
    private final ConsoleInput input;
    private final SnsService sns;

    Main(Database db, ConsoleInput input) {
        this.db = db;
        this.input = input;
        sns = new SnsService(db);
    }

    public static void main(String[] args) {
        ConsoleInput input = new ConsoleInput();
        Path config = Path.of(args.length == 0 ? "db.properties" : args[0]);
        try (Database db = open(config, input)) {
            new Main(db, input).run();
        } catch (NoSuchElementException e) {
            System.out.println("\n입력이 종료되어 프로그램을 닫습니다.");
        } catch (Exception e) {
            System.err.println("실행 중단: " + Database.error(e));
            System.exit(1);
        }
    }

    private static Database open(Path config, ConsoleInput input) throws Exception {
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

    private void register(boolean admin) throws Exception {
        printRows(sns.regions());
        String login = input.text(admin ? "관리자 아이디: " : "가입 아이디: ", 30);
        int region = input.number("지역 ID: ", 1, 999999);
        char[] password = newPassword();
        try {
            SnsService.User user = sns.register(login, password, region, admin);
            db.commit();
            System.out.println("등록 완료. 회원 ID: " + user.id + ", 로그인 아이디: " + user.login);
        } finally { Arrays.fill(password, '\0'); }
    }

    private SnsService.User login() throws Exception {
        String name = input.text("아이디: ", 30);
        char[] password = input.password("비밀번호: ");
        try {
            SnsService.User user = sns.login(name, password);
            db.commit();
            System.out.println(user.login + "님 로그인 완료 (" + (user.admin ? "관리자" : "회원") + ")");
            return user;
        } finally { Arrays.fill(password, '\0'); }
    }

    private char[] newPassword() {
        char[] password = input.password("새 비밀번호(8~128자): ");
        char[] again = null;
        try {
            Passwords.validate(password);
            again = input.password("새 비밀번호 확인: ");
            if (!Arrays.equals(password, again)) throw new IllegalArgumentException("비밀번호 확인이 일치하지 않습니다.");
            return password;
        } catch (RuntimeException e) {
            Arrays.fill(password, '\0');
            throw e;
        } finally { if (again != null) Arrays.fill(again, '\0'); }
    }

    private void run() throws Exception {
        if (!sns.hasAdmin()) {
            System.out.println("최초 관리자 계정을 등록합니다.");
            register(true);
        }
        db.commit();
        SnsService.User user = null;
        while (true) {
            if (user == null) {
                System.out.println("\n=== 로컬 SNS ===\n1. 로그인  2. 회원가입  3. 지역 목록  0. 종료");
            } else {
                System.out.println("\n1. 지역 피드     2. 글 상세      3. 글 작성      4. 글 수정/숨김");
                System.out.println("5. 글 삭제       6. 댓글/답글    7. 댓글 삭제    8. 반응 변경/취소");
                System.out.println("9. 저장/취소    10. 첨부 추가   11. 첨부 삭제   12. 내 활동/저장함");
                System.out.println("13. 지역 변경   14. 비밀번호 변경  15. 회원 탈퇴");
                System.out.println("16. 조회 보고서 10종(관리자)  17. 회원 목록(관리자)  18. 지역 목록  0. 로그아웃");
            }
            int menu = input.number("선택: ", 0, user == null ? 3 : 18);
            if (menu == 0) {
                if (user == null) return;
                user = null;
                continue;
            }
            try {
                if (user == null) {
                    if (menu == 1) user = login();
                    else if (menu == 2) register(false);
                    else { printRows(sns.regions()); db.commit(); }
                } else if (!action(user, menu)) user = null;
            } catch (NoSuchElementException e) { throw e; }
            catch (Exception e) {
                db.rollback();
                System.out.println("처리 실패: " + Database.error(e));
            }
        }
    }

    private boolean action(SnsService.User user, int menu) throws Exception {
        String message = null;
        boolean loggedIn = true;
        switch (menu) {
            case 1: printFeed(sns.feed(user)); break;
            case 2: {
                long post = postId();
                printPostDetail(sns.detail(user, post)); break;
            }
            case 3: {
                String title = input.text("제목: ", 200);
                String body = input.text("본문(한 줄): ", 2000);
                String url = input.line("첨부 URL(없으면 Enter): ");
                String media = url.isEmpty() ? "" : media();
                long id = sns.createPost(user, title, body, url, media);
                message = "작성 완료. 게시글 ID: " + id; break;
            }
            case 4: {
                long post = postId();
                String title = input.text("새 제목: ", 200);
                String body = input.text("새 본문: ", 2000);
                boolean visible = input.number("공개 1 / 숨김 0: ", 0, 1) == 1;
                sns.editPost(user, post, title, body, visible);
                message = "수정 완료."; break;
            }
            case 5: {
                long post = postId();
                if (input.confirm("게시글과 연결된 댓글·첨부·반응·저장을 삭제할까요?")) {
                    sns.deletePost(user, post);
                    message = "삭제 완료.";
                } break;
            }
            case 6: {
                long post = postId();
                long parent = input.number("부모 댓글 ID(일반 댓글은 0): ", 0, 99999999);
                String body = input.text("댓글: ", 1000);
                long id = sns.comment(user, post, parent, body);
                message = "댓글 작성 완료. 댓글 ID: " + id; break;
            }
            case 7: {
                long comment = input.number("댓글 ID: ", 1, 99999999);
                if (input.confirm("댓글과 그 답글을 삭제할까요?")) {
                    sns.deleteComment(user, comment);
                    message = "삭제 완료.";
                } break;
            }
            case 8: {
                long post = postId();
                int choice = input.number("1. 공감  2. 비공감  0. 취소: ", 0, 2);
                String type = choice == 0 ? "CANCEL" : choice == 1 ? "LIKE" : "DISLIKE";
                sns.react(user, post, type);
                message = "반응 처리 완료."; break;
            }
            case 9: {
                long post = postId();
                boolean saved = input.number("1. 저장  0. 저장 취소: ", 0, 1) == 1;
                sns.save(user, post, saved);
                message = "저장 처리 완료."; break;
            }
            case 10: {
                long post = postId();
                String url = input.text("첨부 URL: ", 500);
                String media = media();
                sns.addAttachment(user, post, url, media);
                message = "첨부 완료(URL만 저장하며 파일을 업로드하지 않습니다)."; break;
            }
            case 11: {
                long post = postId();
                int number = input.number("첨부번호: ", 1, 9999);
                if (input.confirm("첨부 URL 등록을 삭제할까요?")) {
                    sns.removeAttachment(user, post, number);
                    message = "첨부 삭제 완료.";
                } break;
            }
            case 12: printMyActivity(sns.activity(user)); break;
            case 13: {
                int region = input.number("새 지역 ID: ", 1, 999999);
                sns.changeRegion(user, region);
                message = "지역 변경 완료. 기존 게시글의 지역은 유지됩니다."; break;
            }
            case 14: {
                char[] old = input.password("현재 비밀번호: ");
                char[] password = null;
                try {
                    password = newPassword();
                    sns.changePassword(user, old, password);
                    message = "비밀번호 변경 완료.";
                } finally { Arrays.fill(old, '\0'); if (password != null) Arrays.fill(password, '\0'); }
                break;
            }
            case 15: {
                if (!input.confirm("본인 글·댓글·반응·저장과 계정을 삭제합니다. 본인 글/댓글에 달린 다른 회원의 답글도 삭제됩니다. 탈퇴할까요?")) break;
                char[] password = input.password("현재 비밀번호: ");
                try { sns.withdraw(user, password); }
                finally { Arrays.fill(password, '\0'); }
                message = "탈퇴 완료."; loggedIn = false; break;
            }
            case 16: report(user); break;
            case 17: printRows(sns.members(user)); break;
            case 18: printRows(sns.regions()); break;
            default: throw new IllegalArgumentException("잘못된 메뉴입니다.");
        }
        db.commit();
        if (message != null) System.out.println(message);
        return loggedIn;
    }

    private long postId() { return input.number("게시글 ID: ", 1, 99999999); }

    private void printFeed(java.util.List<FeedPost> posts) {
        int number = 0;
        for (FeedPost post : posts) {
            System.out.println("--- " + (++number) + " ---");
            System.out.println("POST_ID: " + post.postId);
            System.out.println("TITLE: " + post.title.replaceAll("[\\p{Cntrl}&&[^\\n\\t]]", " "));
            System.out.println("AUTHOR_ID: " + post.authorId);
            System.out.println("REGION_ID: " + post.regionId);
            System.out.println("CREATED_TIME: " + post.createdTime);
        }
        System.out.println("조회 결과: " + posts.size() + "건");
    }

    private void printPostDetail(PostDetail result) {
        printRows(result.post);
        System.out.println("[첨부파일]");
        printRows(result.attachments);
        System.out.println("[댓글 / 답글]");
        printRows(result.comments);
    }

    private void printMyActivity(MyActivity result) {
        System.out.println("[내 정보]");
        printRows(result.profile);
        System.out.println("[내 게시글]");
        printRows(result.posts);
        System.out.println("[내 댓글]");
        printRows(result.comments);
        System.out.println("[내 저장함: 현재 지역과 이웃 지역의 공개 글]");
        printRows(result.savedPosts);
    }

    private void printRows(QueryResult result) {
        int number = 0;
        for (java.util.List<String> row : result.rows) {
            System.out.println("--- " + (++number) + " ---");
            for (int i = 0; i < row.size(); i++) {
                String value = row.get(i);
                if (value != null) value = value.replaceAll("[\\p{Cntrl}&&[^\\n\\t]]", " ");
                System.out.println(result.columns.get(i) + ": " + (value == null ? "-" : value));
            }
        }
        System.out.println("조회 결과: " + result.rows.size() + "건");
    }

    private String media() {
        return input.number("첨부 유형 1. 이미지 / 2. 동영상: ", 1, 2) == 1 ? "image" : "video";
    }

    private void report(SnsService.User user) throws Exception {
        SnsService.requireAdmin(user);
        for (int i = 0; i < Queries.TITLES.size(); i++) System.out.println((i + 1) + ". " + Queries.TITLES.get(i));
        int id = input.number("조회 번호(0: 돌아가기): ", 0, 10);
        if (id == 0) return;
        Object value;
        switch (id) {
            case 1: case 9: value = input.date("시작일 YYYY-MM-DD (샘플: 2026-10-01): "); break;
            case 2: case 8: value = input.number("지역 ID (샘플: 101): ", 1, 999999); break;
            case 4: case 10: value = input.number("지역 ID (0: 전체): ", 0, 999999); break;
            case 3: case 7: value = input.number("최소 개수: ", 0, 99999999); break;
            case 5: value = media(); break;
            case 6: value = input.number("회원 ID (샘플: 1): ", 1, 99999999); break;
            default: throw new IllegalArgumentException("잘못된 조회 번호입니다.");
        }
        printRows(Queries.run(db, id, value));
    }
}
