package com.emm.mygame.backend.platform.infrastructure.http;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

@TestComponent
class RefusingFilter extends OncePerRequestFilter {

  static final String SIGNED_OUT = "/signed-out";
  static final String FORBIDDEN = "/forbidden";

  static Authentication player() {
    return new TestingAuthenticationToken("player", "", "PLAYER");
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    switch (request.getRequestURI()) {
      case SIGNED_OUT -> throw new AccessDeniedException("a session is required");
      case FORBIDDEN -> {
        SecurityContextHolder.getContext().setAuthentication(player());
        throw new AccessDeniedException("the player may not");
      }
      default -> chain.doFilter(request, response);
    }
  }
}
