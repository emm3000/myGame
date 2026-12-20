package com.emm.mygame.backend.platform.infrastructure.http;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.webmvc.error.ErrorAttributes;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class ServerFailureFilter extends OncePerRequestFilter {

  private static final Logger LOG = LoggerFactory.getLogger(ServerFailureFilter.class);

  private final ErrorAttributes errors;

  ServerFailureFilter(ErrorAttributes errors) {
    this.errors = errors;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws IOException {
    Optional<Throwable> failure = failureOf(request, response, chain);
    if (failure.isPresent()) {
      response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }
    if (response.getStatus() >= HttpServletResponse.SC_INTERNAL_SERVER_ERROR) {
      String answered =
          request.getMethod() + " " + request.getRequestURI() + " " + response.getStatus();
      LOG.error(
          failure
              .or(() -> resolvedBySpringMvc(request))
              .map(thrown -> answered + " " + causeOf(thrown))
              .orElse(answered));
    }
  }

  private static Optional<Throwable> failureOf(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain) {
    try {
      chain.doFilter(request, response);
      return Optional.empty();
    } catch (Exception | Error failure) {
      return Optional.of(failure);
    }
  }

  private Optional<Throwable> resolvedBySpringMvc(HttpServletRequest request) {
    return Optional.ofNullable(errors.getError(new ServletWebRequest(request)));
  }

  private static String causeOf(Throwable failure) {
    Throwable thrown =
        failure instanceof ServletException && failure.getCause() != null
            ? failure.getCause()
            : failure;
    String className = thrown.getClass().getSimpleName();
    return sqlStateOf(thrown).map(state -> className + " " + state).orElse(className);
  }

  private static Optional<String> sqlStateOf(Throwable thrown) {
    return Stream.iterate(thrown, Objects::nonNull, Throwable::getCause)
        .filter(SQLException.class::isInstance)
        .map(SQLException.class::cast)
        .map(SQLException::getSQLState)
        .filter(Objects::nonNull)
        .findFirst();
  }
}
