package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;

class SessionAuthenticationConverterTest {

  @Test
  void the_authentication_it_asks_for_never_prints_the_token() {
    var signOut = new MockHttpServletRequest();
    signOut.addHeader(HttpHeaders.AUTHORIZATION, "Bearer phone-session");

    assertThat(new SessionAuthenticationConverter(new SessionCookie("true")).convert(signOut))
        .isNotNull()
        .asString()
        .doesNotContain("phone-session");
  }
}
