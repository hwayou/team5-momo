package kr.ac.knu.team5.momo.web;

import java.sql.SQLException;
import javax.sql.DataSource;
import kr.ac.knu.team5.momo.community.Database;
import kr.ac.knu.team5.momo.community.SnsService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class CommentController {
    private final DataSource dataSource;

    public CommentController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @PostMapping("/posts/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CreateCommentResponse create(@PathVariable("postId") long postId,
                                        @RequestBody CreateCommentRequest request,
                                        @SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        long parentId = request.parentId() == null ? 0L : request.parentId();
        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            long commentId = sns.comment(user, postId, parentId, request.body());
            db.commit();
            return new CreateCommentResponse(commentId);
        } catch (SnsService.PostNotFoundException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
    }

    @DeleteMapping("/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("commentId") long commentId,
                       @SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            sns.deleteComment(user, commentId);
            db.commit();
        }
    }
}
