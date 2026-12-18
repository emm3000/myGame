package com.emm.mygame.backend.platform.infrastructure.http;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.filter.OncePerRequestFilter;

@TestComponent
class RefusingFilter extends OncePerRequestFilter {

  static final String SIGNED_OUT = "/signed-out";

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    if (SIGNED_OUT.equals(request.getRequestURI())) {
      throw new AccessDeniedException("a session is required");
    }
    chain.doFilter(request, response);
  }
}
