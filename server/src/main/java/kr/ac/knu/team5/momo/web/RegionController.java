package kr.ac.knu.team5.momo.web;

import java.sql.SQLException;
import javax.sql.DataSource;
import kr.ac.knu.team5.momo.community.Database;
import kr.ac.knu.team5.momo.community.QueryResult;
import kr.ac.knu.team5.momo.community.SnsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RegionController {
    private final DataSource dataSource;

    public RegionController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/regions")
    public QueryResult regions() throws SQLException {
        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            QueryResult regions = sns.regions();
            db.commit();
            return regions;
        }
    }
}
