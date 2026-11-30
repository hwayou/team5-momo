package kr.ac.knu.team5.momo.web;

import java.sql.SQLException;
import java.util.List;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import org.springframework.web.bind.annotation.RequestParam;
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
    public List<FeedPost> feed(@RequestParam(required = false) String cursor,
                               @RequestParam(defaultValue = "") String search,
                               @SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        String beforeTime = null;
        long beforeId = 0;
        if (cursor != null) {
            if (!cursor.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}\\.[0-9]{9}_[1-9][0-9]{0,7}")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "잘못된 피드 커서입니다.");
            }
            String[] parts = cursor.split("_");
            try {
                LocalDateTime.parse(parts[0]);
            } catch (DateTimeParseException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "잘못된 피드 시각입니다.", e);
            }
            beforeTime = parts[0];
            beforeId = Long.parseLong(parts[1]);
        }
        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            List<FeedPost> posts = sns.feedPage(user, beforeTime, beforeId, search.trim());
            db.commit();
            return posts;
        }
    }
}
