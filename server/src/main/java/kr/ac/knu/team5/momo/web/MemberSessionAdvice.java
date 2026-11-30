package kr.ac.knu.team5.momo.web;

import jakarta.servlet.http.HttpSession;
import kr.ac.knu.team5.momo.community.SnsService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class MemberSessionAdvice {
    @ExceptionHandler(SnsService.ExpiredMemberSession.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public void expired(HttpSession session) {
        session.invalidate();
    }
}
