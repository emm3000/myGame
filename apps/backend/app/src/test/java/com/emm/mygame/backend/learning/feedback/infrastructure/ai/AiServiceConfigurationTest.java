package com.emm.mygame.backend.learning.feedback.infrastructure.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedbackService;
import org.assertj.core.util.Throwables;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.annotation.ReflectiveRuntimeHintsRegistrar;
import org.springframework.aot.hint.predicate.RuntimeHintsPredicates;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.PropertyPlaceholderAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class AiServiceConfigurationTest {

  private static final String AI_SERVICE_URL = "AI_SERVICE_URL=https://ai.example";
  private static final String AI_SERVICE_TOKEN = "AI_SERVICE_TOKEN=secret";

  private final ApplicationContextRunner application =
      new ApplicationContextRunner()
          .withConfiguration(
              AutoConfigurations.of(
                  PropertyPlaceholderAutoConfiguration.class, JacksonAutoConfiguration.class))
          .withUserConfiguration(AiServiceConfiguration.class);

  @ParameterizedTest
  @ValueSource(strings = {"https://ai.example", "http://127.0.0.1:8090/", "HTTPS://ai.example"})
  void starts_with_both_variables(String url) {
    application
        .withPropertyValues("AI_SERVICE_URL=" + url, AI_SERVICE_TOKEN)
        .run(context -> assertThat(context).hasSingleBean(SentenceFeedbackService.class));
  }

  @Test
  void does_not_start_without_the_url() {
    assertStartNames("AI_SERVICE_URL must be", AI_SERVICE_TOKEN);
  }

  @Test
  void does_not_start_without_the_token() {
    assertStartNames("AI_SERVICE_TOKEN must be", AI_SERVICE_URL);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "secret",
        "https:",
        "https://",
        "ftp://ana:secret@ai.example",
        "https://ana:secret@ai.example:port",
        "https://ana:secret@ai.example:65536",
        "https://ana:secret@ai.example/a b",
        "https://ana:secret${nowhere}@ai.example"
      })
  void does_not_start_on_a_malformed_url_and_never_prints_it(String url) {
    assertStartNames("AI_SERVICE_URL must be", "AI_SERVICE_URL=" + url, AI_SERVICE_TOKEN);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "secret word", "secret\nword", "secretñ", "secret${nowhere}"})
  void does_not_start_on_a_token_no_header_can_carry_and_never_prints_it(String token) {
    assertStartNames("AI_SERVICE_TOKEN must be", AI_SERVICE_URL, "AI_SERVICE_TOKEN=" + token);
  }

  @ParameterizedTest
  @ValueSource(classes = {SentenceFeedbackRequest.class, ServiceAnswer.class, ServiceRefusal.class})
  void the_native_executable_can_bind_each_record_of_the_wire(Class<?> bound) {
    var hints = new RuntimeHints();

    new ReflectiveRuntimeHintsRegistrar().registerRuntimeHints(hints, AiServiceConfiguration.class);

    assertThat(
            RuntimeHintsPredicates.reflection()
                .onConstructorInvocation(bound.getDeclaredConstructors()[0]))
        .accepts(hints);
  }

  private void assertStartNames(String variable, String... values) {
    application
        .withPropertyValues(values)
        .run(context ->
            assertThat(context)
                .getFailure()
                .hasStackTraceContaining(variable)
                .extracting(Throwables::getStackTrace)
                .asString()
                .doesNotContain("secret"));
  }
}
