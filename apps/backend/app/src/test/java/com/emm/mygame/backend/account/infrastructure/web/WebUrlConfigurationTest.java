package com.emm.mygame.backend.account.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.WebUrl;
import org.assertj.core.util.Throwables;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class WebUrlConfigurationTest {

  private final ApplicationContextRunner application =
      new ApplicationContextRunner()
          .withPropertyValues("SMTP_PASSWORD=secret")
          .withUserConfiguration(WebUrlConfiguration.class);

  @Test
  void binds_the_webs_url() {
    application
        .withPropertyValues("WEB_URL=https://townword.example")
        .run(context ->
            assertThat(context.getBean(WebUrl.class))
                .isEqualTo(new WebUrl("https://townword.example")));
  }

  @Test
  void does_not_start_without_the_webs_url() {
    assertStartNamesTheVariable(application);
  }

  @ParameterizedTest
  @ValueSource(strings = {"https://${SMTP_PASSWORD} example", "https://${nowhere}secret"})
  void does_not_start_on_a_malformed_url_and_never_prints_it(String webUrl) {
    assertStartNamesTheVariable(application.withPropertyValues("WEB_URL=" + webUrl));
  }

  private static void assertStartNamesTheVariable(ApplicationContextRunner application) {
    application.run(context ->
        assertThat(context)
            .getFailure()
            .hasStackTraceContaining("WEB_URL must be")
            .extracting(Throwables::getStackTrace)
            .asString()
            .doesNotContain("secret"));
  }
}
