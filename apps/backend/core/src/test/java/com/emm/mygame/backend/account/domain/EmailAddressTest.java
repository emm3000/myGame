package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EmailAddressTest {

  private static final Pattern EMAIL = Pattern.compile(EmailAddress.PATTERN);
  private static final int LONG = 100_000;

  @ParameterizedTest
  @ValueSource(
      strings = {"ana@example.com", "Ana.O'Hara+news@mail.example.co.uk", "_a-1@1-a.example.com"})
  void accepts_an_address(String address) {
    assertThat(EMAIL.matcher(address).matches()).isTrue();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "ana",
        "ana@localhost",
        ".ana@example.com",
        "ana.@example.com",
        "ana..maria@example.com",
        "ana'@example.com",
        "ana@-example.com",
        "ana@example.c",
        "ana@example.com\n",
        " ana@example.com",
        "añа@example.com"
      })
  void refuses_a_text_that_is_no_address(String text) {
    assertThat(EMAIL.matcher(text).matches()).isFalse();
  }

  @ParameterizedTest
  @ValueSource(strings = {"ana@localhost", " ana@example.com", "ana@example.com\n"})
  void a_malformed_address_is_refused_untrimmed(String written) {
    assertThatThrownBy(() -> EmailAddress.of(written)).isInstanceOf(MalformedEmailException.class);
  }

  @Test
  void never_prints_its_value() {
    assertThat(EmailAddress.of("ana@example.com").toString().contains("ana")).isFalse();
  }

  @Test
  @Timeout(value = 5, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
  void refuses_a_long_hostile_text_in_bounded_time() {
    Stream<String> hostileTexts =
        Stream.of(
            "a".repeat(LONG),
            "a.".repeat(LONG),
            "a".repeat(LONG) + "'@example.com",
            "a@" + "a".repeat(LONG),
            "a@" + "a-".repeat(LONG),
            "a@" + "a.".repeat(LONG) + "1");

    assertThat(hostileTexts).noneMatch(text -> EMAIL.matcher(text).matches());
  }
}
