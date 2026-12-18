package com.emm.mygame.backend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootTest(useMainMethod = SpringBootTest.UseMainMethod.ALWAYS)
class BackendApplicationTest {

  private final ConfigurableApplicationContext context;

  BackendApplicationTest(ConfigurableApplicationContext context) {
    this.context = context;
  }

  @Test
  void the_application_context_loads() {
    assertThat(context.isActive()).isTrue();
  }
}
