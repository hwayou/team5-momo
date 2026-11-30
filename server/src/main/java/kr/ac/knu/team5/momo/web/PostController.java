package kr.ac.knu.team5.momo.web;

import java.sql.SQLException;
import javax.sql.DataSource;
import kr.ac.knu.team5.momo.community.Database;
import kr.ac.knu.team5.momo.community.PostDetail;
import kr.ac.knu.team5.momo.community.SnsService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class PostController {
    private final DataSource dataSource;

    public PostController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/posts/{id}")
    public PostDetail detail(@PathVariable("id") long postId,
                             @SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);

        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            PostDetail detail = sns.detail(user, postId);
            db.commit();
            return detail;
        } catch (SnsService.PostNotFoundException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
            e.getMessage(), e);
        }
    }
}
