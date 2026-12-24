package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.account.domain.SessionRepository;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.authentication.AuthenticationFilter;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
class SessionSecurityConfiguration {

  private static final PathPatternRequestMatcher.Builder ROUTES =
      PathPatternRequestMatcher.withDefaults();

  private static final RequestMatcher SIGNED_IN_ROUTES =
      new OrRequestMatcher(
          ROUTES.matcher(HttpMethod.GET, "/auth/session"),
          ROUTES.matcher(HttpMethod.HEAD, "/auth/session"),
          ROUTES.matcher(HttpMethod.POST, "/auth/sign-out"),
          ROUTES.matcher(HttpMethod.POST, "/auth/verify-email/resend"),
          ROUTES.matcher(HttpMethod.GET, "/frames"),
          ROUTES.matcher(HttpMethod.HEAD, "/frames"),
          ROUTES.matcher(HttpMethod.GET, "/learner"),
          ROUTES.matcher(HttpMethod.HEAD, "/learner"),
          ROUTES.matcher(HttpMethod.POST, "/lessons"),
          ROUTES.matcher(HttpMethod.GET, "/lessons/{lessonId}"),
          ROUTES.matcher(HttpMethod.HEAD, "/lessons/{lessonId}"),
          ROUTES.matcher(HttpMethod.GET, "/placement"),
          ROUTES.matcher(HttpMethod.HEAD, "/placement"),
          ROUTES.matcher(HttpMethod.POST, "/placement"),
          ROUTES.matcher(HttpMethod.POST, "/placement/answers"),
          ROUTES.matcher(HttpMethod.POST, "/placement/skip"),
          ROUTES.matcher(HttpMethod.PUT, "/player/scaffold"),
          ROUTES.matcher(HttpMethod.GET, "/reviews"),
          ROUTES.matcher(HttpMethod.HEAD, "/reviews"),
          ROUTES.matcher(HttpMethod.POST, "/reviews/{wordId}/answer"),
          ROUTES.matcher(HttpMethod.POST, "/reviews/{wordId}/hint"),
          ROUTES.matcher(HttpMethod.POST, "/reviews/{wordId}/grade"),
          ROUTES.matcher(HttpMethod.POST, "/sentence-feedback"),
          ROUTES.matcher(HttpMethod.GET, "/texts/{textId}"),
          ROUTES.matcher(HttpMethod.HEAD, "/texts/{textId}"),
          ROUTES.matcher(HttpMethod.GET, "/words"),
          ROUTES.matcher(HttpMethod.HEAD, "/words"));

  @Bean
  Customizer<HttpSecurity> signedInRoutes(
      SessionRepository sessions, SessionCookie sessionCookie, Clock clock) {
    var filter =
        new AuthenticationFilter(
            new SessionAuthenticationManager(sessions, clock),
            new SessionAuthenticationConverter(sessionCookie));
    filter.setRequestMatcher(SIGNED_IN_ROUTES);
    filter.setSuccessHandler(renewedCookie(sessionCookie));
    return http ->
        http.addFilter(filter)
            .authorizeHttpRequests(
                requests -> requests.requestMatchers(SIGNED_IN_ROUTES).authenticated());
  }

  private static AuthenticationSuccessHandler renewedCookie(SessionCookie sessionCookie) {
    return (request, response, authentication) -> {
      Session session = (Session) authentication.getPrincipal();
      sessionCookie
          .tokenIn(request)
          .map(token -> sessionCookie.carrying(token, session.expiresAt()))
          .ifPresent(cookie -> response.addHeader(HttpHeaders.SET_COOKIE, cookie));
    };
  }
}
