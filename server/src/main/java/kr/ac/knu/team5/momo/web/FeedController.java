package kr.ac.knu.team5.momo.web;

import java.sql.SQLException;
import java.util.List;
import javax.sql.DataSource;
import kr.ac.knu.team5.momo.community.Database;
import kr.ac.knu.team5.momo.community.FeedPost;
import kr.ac.knu.team5.momo.community.SnsService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FeedController {
    private final DataSource dataSource;

    public FeedController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/feed")
    public List<FeedPost> feed(@SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            List<FeedPost> posts = sns.feed(user);
            db.commit();
            return posts;
        }
    }
}
