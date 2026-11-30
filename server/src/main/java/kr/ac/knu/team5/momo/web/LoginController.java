package kr.ac.knu.team5.momo.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.net.URI;
import java.util.Arrays;
import javax.sql.DataSource;
import kr.ac.knu.team5.momo.community.Database;
import kr.ac.knu.team5.momo.community.SnsService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class LoginController {
    static final String USER = "loggedInUser";
    private final DataSource dataSource;

    public LoginController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/login")
    public String form() {
        return "redirect:/momo/index.html";
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) return ResponseEntity.noContent().build();
        session.invalidate();
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    public ResponseEntity<Void> login(@RequestParam String login, @RequestParam char[] password,
                                      @RequestParam(defaultValue = "false") boolean web,
                                      HttpServletRequest request) throws Exception {
        SnsService.User user;
        try (Database db = new Database(dataSource.getConnection())) {
            user = new SnsService(db).login(login, password);
            db.commit();
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, e.getMessage());
        } finally {
            Arrays.fill(password, '\0');
        }
        if (request.getSession(false) != null) request.changeSessionId();
        request.getSession().setAttribute(USER, user);
        if (web) return ResponseEntity.noContent().build();
        String destination = "/feed";
        return ResponseEntity.status(HttpStatus.SEE_OTHER).location(URI.create(request.getContextPath() + destination)).build();
    }
}
