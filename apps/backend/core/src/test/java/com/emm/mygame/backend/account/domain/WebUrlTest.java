package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WebUrlTest {

  @Test
  void drops_the_slash_at_its_end() {
    assertThat(new WebUrl("https://townword.example/").value())
        .isEqualTo("https://townword.example");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "http://", "ftp://townword.example", "https://townword example"})
  void refuses_what_is_not_an_http_url_with_a_host(String malformed) {
    assertThatThrownBy(() -> new WebUrl(malformed)).isInstanceOf(IllegalArgumentException.class);
  }
}
