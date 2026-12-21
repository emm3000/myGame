package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.domain.TokenDigest;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationConverter;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;

class SessionAuthenticationConverter implements AuthenticationConverter {

  private static final Pattern BEARER = Pattern.compile("Bearer +(\\S+)", Pattern.CASE_INSENSITIVE);

  private final SessionCookie sessionCookie;

  SessionAuthenticationConverter(SessionCookie sessionCookie) {
    this.sessionCookie = sessionCookie;
  }

  @Override
  public Authentication convert(HttpServletRequest request) {
    return sessionCookie
        .tokenIn(request)
        .or(() -> bearerTokenIn(request))
        .map(token -> new PreAuthenticatedAuthenticationToken(TokenDigest.of(token), null))
        .orElse(null);
  }

  private static Optional<String> bearerTokenIn(HttpServletRequest request) {
    return Optional.ofNullable(request.getHeader(HttpHeaders.AUTHORIZATION))
        .map(BEARER::matcher)
        .filter(Matcher::matches)
        .map(bearer -> bearer.group(1));
  }
}
