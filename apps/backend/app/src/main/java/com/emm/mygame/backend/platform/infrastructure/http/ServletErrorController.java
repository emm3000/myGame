package com.emm.mygame.backend.platform.infrastructure.http;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ServletErrorController implements ErrorController {

  @RequestMapping("/error")
  ResponseEntity<String> error(HttpServletRequest request, HttpServletResponse response) {
    response.setHeader(HttpHeaders.ALLOW, null);
    if (!(request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE) instanceof Integer status)) {
      return HonoAnswers.notFound();
    }
    if (status == HttpServletResponse.SC_BAD_REQUEST) {
      return HonoAnswers.malformedRequest();
    }
    return status >= HttpServletResponse.SC_INTERNAL_SERVER_ERROR
        ? HonoAnswers.serverFailure()
        : HonoAnswers.notFound();
  }
}
