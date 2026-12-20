package com.emm.mygame.backend.platform.infrastructure.http;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.web.filter.OncePerRequestFilter;

@TestComponent
class FailingFilter extends OncePerRequestFilter {

  static final String THROWS = "/filter-throws";
  static final String THROWS_AN_ERROR = "/filter-throws-an-error";
  static final String SENDS_503 = "/filter-sends-503";
  static final String MESSAGE = "a filter failed for ana@example.com";

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    switch (request.getRequestURI()) {
      case THROWS -> throw new IllegalStateException(MESSAGE);
      case THROWS_AN_ERROR -> throw new NoClassDefFoundError(MESSAGE);
      case SENDS_503 -> response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, MESSAGE);
      default -> chain.doFilter(request, response);
    }
  }
}
