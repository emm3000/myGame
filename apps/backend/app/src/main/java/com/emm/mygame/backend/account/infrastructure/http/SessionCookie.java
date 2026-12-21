package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

@Component
class SessionCookie {

  private static final String NAME = "session";
  private static final DateTimeFormatter EXPIRES =
      DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss 'GMT'", Locale.US)
          .withZone(ZoneOffset.UTC);

  private final String protection;

  SessionCookie(@Value("${SESSION_COOKIE_SECURE:true}") String secure) {
    this.protection = "; HttpOnly" + (secure.equals("false") ? "" : "; Secure") + "; SameSite=Lax";
  }

  Optional<String> tokenIn(HttpServletRequest request) {
    return Optional.ofNullable(WebUtils.getCookie(request, NAME)).map(Cookie::getValue);
  }

  String carrying(String token, Instant expiresAt) {
    return "%s=%s; Max-Age=%d; Path=/; Expires=%s%s"
        .formatted(
            NAME, token, Session.LIFETIME.toSeconds(), EXPIRES.format(expiresAt), protection);
  }

  String cleared() {
    return NAME + "=; Max-Age=0; Path=/" + protection;
  }
}
