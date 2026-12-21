package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.account.domain.SessionRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SignOutController {

  private final SessionRepository sessions;
  private final SessionCookie sessionCookie;

  SignOutController(SessionRepository sessions, SessionCookie sessionCookie) {
    this.sessions = sessions;
    this.sessionCookie = sessionCookie;
  }

  @PostMapping("/auth/sign-out")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void signOut(@AuthenticationPrincipal Session session, HttpServletResponse response) {
    sessions.close(session.digest());
    response.addHeader(HttpHeaders.SET_COOKIE, sessionCookie.cleared());
  }
}
