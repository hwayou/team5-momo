package kr.ac.knu.team5.momo.web;

import jakarta.servlet.http.HttpSession;
import java.sql.SQLException;
import java.util.Arrays;
import javax.sql.DataSource;
import kr.ac.knu.team5.momo.community.Database;
import kr.ac.knu.team5.momo.community.SnsService;
import kr.ac.knu.team5.momo.community.SnsService.User;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class MemberController {
    private final DataSource dataSource;

    public MemberController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public record RegisterRequest(String login, char[] password, Integer regionId) {}
    public record RegisterResponse(long memberId, String login) {}
    public record ChangeRegionRequest(Integer regionId) {}
    public record ChangePasswordRequest(char[] oldPassword, char[] newPassword) {}
    public record WithdrawRequest(char[] password) {}

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(@RequestBody WithdrawRequest request,
                         @SessionAttribute(name = LoginController.USER, required = false) User user,
                         HttpSession session) throws Exception {
        char[] password = request.password();
        try {
            if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
            if (password == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "현재 비밀번호가 필요합니다.");
            try (Database db = new Database(dataSource.getConnection())) {
                SnsService sns = new SnsService(db);
                sns.withdraw(user, password);
                db.commit();
                session.invalidate();
            }
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } finally {
            if (password != null) Arrays.fill(password, '\0');
        }
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@RequestBody ChangePasswordRequest request,
                               @SessionAttribute(name = LoginController.USER, required = false) User user)
            throws Exception {
        char[] oldPassword = request.oldPassword();
        char[] newPassword = request.newPassword();
        try {
            if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
            if (oldPassword == null || newPassword == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "현재 비밀번호와 새 비밀번호가 필요합니다.");
            }
            try (Database db = new Database(dataSource.getConnection())) {
                SnsService sns = new SnsService(db);
                sns.changePassword(user, oldPassword, newPassword);
                db.commit();
            }
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } finally {
            if (oldPassword != null) Arrays.fill(oldPassword, '\0');
            if (newPassword != null) Arrays.fill(newPassword, '\0');
        }
    }

    @PutMapping("/me/region")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeRegion(@RequestBody ChangeRegionRequest request,
                             @SessionAttribute(name = LoginController.USER, required = false) User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (request.regionId() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "지역 ID가 필요합니다.");
        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            sns.changeRegion(user, request.regionId());
            db.commit();
        }
    }

    @PostMapping("/members")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@RequestBody RegisterRequest request) throws Exception {
        char[] password = request.password();
        if (password == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "비밀번호가 필요합니다.");
        try {
            if (request.login() == null || request.regionId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "아이디와 지역 ID가 필요합니다.");
            }
            try (Database db = new Database(dataSource.getConnection())) {
                SnsService sns = new SnsService(db);
                User user = sns.register(request.login(), password, request.regionId(), false);
                db.commit();
                return new RegisterResponse(user.id, user.login);
            }
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } finally {
            Arrays.fill(password, '\0');
        }
    }
}
