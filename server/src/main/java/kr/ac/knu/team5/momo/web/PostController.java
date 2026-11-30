package kr.ac.knu.team5.momo.web;

import java.sql.SQLException;
import javax.sql.DataSource;
import kr.ac.knu.team5.momo.community.Database;
import kr.ac.knu.team5.momo.community.PostDetail;
import kr.ac.knu.team5.momo.community.SnsService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class PostController {
    private final DataSource dataSource;

    public PostController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public record CreatePostRequest(String title, String body, String url, String media) {}
    public record CreatePostResponse(long postId) {}
    public record EditPostRequest(String title, String body, Boolean visible) {}
    public record PostReactionRequest(String type) {}
    public record SavePostRequest(Boolean saved) {}
    public record AddAttachmentRequest(String url, String media) {}

    @PostMapping("/posts/{postId}/attachments")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addAttachment(@PathVariable("postId") long postId, @RequestBody AddAttachmentRequest request,
                              @SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            sns.addAttachment(user, postId, request.url(), request.media());
            db.commit();
        }
    }

    @DeleteMapping("/posts/{postId}/attachments/{attachmentNo}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeAttachment(@PathVariable("postId") long postId, @PathVariable("attachmentNo") int attachmentNo,
                                 @SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            sns.removeAttachment(user, postId, attachmentNo);
            db.commit();
        }
    }

    @ExceptionHandler(SnsService.PostPermissionException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public void forbidden() {}

    @ExceptionHandler(SnsService.PostNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public void notFound() {}
    
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void invalidInput() {}

    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public CreatePostResponse create(@RequestBody CreatePostRequest request,
                                     @SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);

        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            long postId = sns.createPost(user, request.title(), request.body(), request.url(), request.media());
            db.commit();
            return new CreatePostResponse(postId);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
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

    @PutMapping("/posts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void edit(@PathVariable("id") long postId, @RequestBody EditPostRequest request,
                     @SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (request.visible() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "공개 여부가 필요합니다.");

        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            sns.editPost(user, postId, request.title(), request.body(), request.visible());
            db.commit();
        }
    }

    @DeleteMapping("/posts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") long postId,
                       @SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);

        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            sns.deletePost(user, postId);
            db.commit();
        }
    }
    
    @PutMapping("/posts/{postId}/save")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void save(@PathVariable("postId") long postId, @RequestBody SavePostRequest request,
                     @SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (request.saved() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "저장 여부가 필요합니다.");
        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            sns.save(user, postId, request.saved());
            db.commit();
        }
    }

    @PutMapping("/posts/{postId}/reaction")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void react(@PathVariable("postId") long postId, @RequestBody PostReactionRequest request,
                      @SessionAttribute(name = LoginController.USER, required = false) SnsService.User user)
            throws SQLException {
        if (user == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);

        try (Database db = new Database(dataSource.getConnection())) {
            SnsService sns = new SnsService(db);
            sns.react(user, postId, request.type());
            db.commit();
        }
    }
}
