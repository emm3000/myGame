package com.emm.mygame.backend.account.infrastructure.web;

import com.emm.mygame.backend.account.domain.WebUrl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
class WebUrlConfiguration {

  @Bean
  WebUrl webUrl(Environment environment) {
    try {
      return new WebUrl(environment.getProperty("WEB_URL", ""));
    } catch (IllegalArgumentException malformed) {
      throw new IllegalStateException("WEB_URL must be an http:// or https:// URL with a host");
    }
  }
}
