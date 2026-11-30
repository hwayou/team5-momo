package kr.ac.knu.team5.momo.web;

import java.sql.SQLException;
import javax.sql.DataSource;
import kr.ac.knu.team5.momo.community.Database;
import kr.ac.knu.team5.momo.community.MyActivity;
import kr.ac.knu.team5.momo.community.SnsService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class MyActivityController {
    private final DataSource dataSource;

    public MyActivityController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/me/activity")
    public MyActivity activity(@SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            MyActivity activity = sns.activity(user);
            db.commit();
            return activity;
        }
    }
}
