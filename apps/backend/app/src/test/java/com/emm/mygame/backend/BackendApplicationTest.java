package com.emm.mygame.backend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootTest(useMainMethod = SpringBootTest.UseMainMethod.ALWAYS)
@ExtendWith(OutputCaptureExtension.class)
class BackendApplicationTest extends SharedPostgres {

  private final ConfigurableApplicationContext context;

  BackendApplicationTest(ConfigurableApplicationContext context) {
    this.context = context;
  }

  @Test
  void the_application_context_loads() {
    assertThat(context.isActive()).isTrue();
  }

  @Test
  void the_application_starts_with_no_generated_password(CapturedOutput output) {
    assertThat(output)
        .contains("Started BackendApplication")
        .doesNotContain("Using generated security password");
  }
}
