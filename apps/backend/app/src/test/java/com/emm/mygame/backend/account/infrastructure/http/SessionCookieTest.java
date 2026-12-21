package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class SessionCookieTest {

  @Test
  void loses_secure_when_the_setting_is_false() {
    assertThat(clearingWith("SESSION_COOKIE_SECURE=false"))
        .isEqualTo("session=; Max-Age=0; Path=/; HttpOnly; SameSite=Lax");
  }

  @ParameterizedTest
  @ValueSource(strings = {"true", "", "no", "off", "0", "False", "flase"})
  void keeps_secure_for_every_other_value(String setting) {
    assertThat(clearingWith("SESSION_COOKIE_SECURE=" + setting)).contains("; Secure");
  }

  @Test
  void keeps_secure_when_the_setting_is_missing() {
    assertThat(clearingWith()).contains("; Secure");
  }

  private static String clearingWith(String... settings) {
    var clearing = new AtomicReference<String>();
    new ApplicationContextRunner()
        .withBean(SessionCookie.class)
        .withPropertyValues(settings)
        .run(context -> clearing.set(context.getBean(SessionCookie.class).cleared()));
    return clearing.get();
  }
}
