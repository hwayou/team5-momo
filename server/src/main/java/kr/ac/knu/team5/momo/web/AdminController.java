package kr.ac.knu.team5.momo.web;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.sql.DataSource;
import kr.ac.knu.team5.momo.community.Database;
import kr.ac.knu.team5.momo.community.Queries;
import kr.ac.knu.team5.momo.community.QueryResult;
import kr.ac.knu.team5.momo.community.SnsService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AdminController {
    private final DataSource dataSource;

    public AdminController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/admin/members")
    public QueryResult members(@SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        requireAdmin(user);
        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            QueryResult members = sns.members(user);
            db.commit();
            return members;
        }
    }

    @GetMapping("/admin/reports")
    public List<String> reports(@SessionAttribute(name = LoginController.USER, required = false) SnsService.User user) {
        requireAdmin(user);
        return Queries.TITLES;
    }

    @GetMapping("/admin/reports/{id}")
    public QueryResult report(@PathVariable("id") int id, @RequestParam("value") String input,
                              @SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        requireAdmin(user);
        Object value = reportValue(id, input.trim());
        try (Database db = new Database(dataSource.getConnection())) {
            // TODO: 아래 throw 대신 Queries.run(db, id, value)의 결과를 받고, 커밋한 뒤 반환한다.
            throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
        }
    }

    private static void requireAdmin(SnsService.User user) {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (!user.admin) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    private static Object reportValue(int id, String input) {
        return switch (id) {
            case 1, 9 -> {
                try {
                    if (input.length() == 10 && LocalDate.parse(input).getYear() > 0) yield input;
                } catch (DateTimeParseException ignored) {
                    // 아래에서 형식 오류와 존재하지 않는 날짜를 함께 처리한다.
                }
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "시작일은 YYYY-MM-DD로 입력하세요.");
            }
            case 5 -> {
                if (!input.equals("image") && !input.equals("video"))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "첨부 유형은 image 또는 video입니다.");
                yield input;
            }
            case 2, 8 -> number(input, 1, 999999);
            case 4, 10 -> number(input, 0, 999999);
            case 3, 7 -> number(input, 0, 99999999);
            case 6 -> number(input, 1, 99999999);
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "없는 보고서 번호입니다.");
        };
    }

    private static int number(String input, int min, int max) {
        try {
            int value = Integer.parseInt(input);
            if (value >= min && value <= max) return value;
        } catch (NumberFormatException ignored) {
            // 아래에서 숫자 형식과 범위 오류를 함께 처리한다.
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, min + "~" + max + " 사이의 정수를 입력하세요.");
    }
}
