package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RequestPasswordResetRequestTest {

  @Test
  void a_request_never_prints_its_email() {
    assertThat(new RequestPasswordResetRequest("ana@example.com").toString())
        .doesNotContain("ana@example.com");
  }
}
