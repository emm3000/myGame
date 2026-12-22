package com.emm.mygame.backend.learning.feedback.infrastructure.ai;

import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedbackService;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.regex.Pattern;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@RegisterReflectionForBinding({
  SentenceFeedbackRequest.class,
  ServiceAnswer.class,
  ServiceRefusal.class
})
class AiServiceConfiguration {

  private static final Duration LONGEST_WAIT = Duration.ofSeconds(20);
  private static final int LAST_PORT = 65_535;
  private static final Pattern PRINTABLE_ASCII = Pattern.compile("[!-~]+");

  @Bean
  SentenceFeedbackService sentenceFeedbackService(Environment environment, JsonMapper json) {
    return serviceAt(readUrl(environment), readToken(environment), LONGEST_WAIT, json);
  }

  private static URI readUrl(Environment environment) {
    try {
      URI url = URI.create(environment.getProperty("AI_SERVICE_URL", ""));
      boolean isWeb =
          "http".equalsIgnoreCase(url.getScheme()) || "https".equalsIgnoreCase(url.getScheme());
      if (!isWeb || url.getHost() == null || url.getPort() > LAST_PORT) {
        throw new IllegalArgumentException("not an http:// or https:// URL with a host");
      }
      return url;
    } catch (IllegalArgumentException malformed) {
      throw new IllegalStateException(
          "AI_SERVICE_URL must be an http:// or https:// URL with a host");
    }
  }

  private static String readToken(Environment environment) {
    try {
      String token = environment.getProperty("AI_SERVICE_TOKEN", "");
      if (!PRINTABLE_ASCII.matcher(token).matches()) {
        throw new IllegalArgumentException("not a token a header can carry");
      }
      return token;
    } catch (IllegalArgumentException malformed) {
      throw new IllegalStateException(
          "AI_SERVICE_TOKEN must be the service's token, in printable ASCII with no space");
    }
  }

  static SentenceFeedbackService serviceAt(URI url, String token, Duration wait, JsonMapper json) {
    return new HttpSentenceFeedbackService(
        HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build(),
        new SentenceFeedbackJson(json),
        url.resolve("/sentence-feedback"),
        token,
        wait);
  }
}
