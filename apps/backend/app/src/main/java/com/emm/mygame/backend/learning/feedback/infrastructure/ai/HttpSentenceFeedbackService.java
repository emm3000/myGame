package com.emm.mygame.backend.learning.feedback.infrastructure.ai;

import com.emm.mygame.backend.learning.feedback.domain.FeedbackEnd;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackFailure;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentence;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedbackService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import tools.jackson.core.JacksonException;

class HttpSentenceFeedbackService implements SentenceFeedbackService {

  private final HttpClient client;
  private final SentenceFeedbackJson json;
  private final HttpRequest.Builder signedRequest;
  private final Duration wait;

  HttpSentenceFeedbackService(
      HttpClient client, SentenceFeedbackJson json, URI endpoint, String token, Duration wait) {
    this.client = client;
    this.json = json;
    this.signedRequest =
        HttpRequest.newBuilder(endpoint)
            .header("Authorization", "Bearer " + token)
            .header("Content-Type", "application/json");
    this.wait = wait;
  }

  @Override
  public FeedbackEnd ask(OwnSentence sentence) {
    CompletableFuture<HttpResponse<String>> response =
        client.sendAsync(requestAbout(sentence), BodyHandlers.ofString(StandardCharsets.UTF_8));
    try {
      return read(response.get(wait.toMillis(), TimeUnit.MILLISECONDS));
    } catch (TimeoutException late) {
      return new FeedbackFailure("TimedOut");
    } catch (ExecutionException | JacksonException broken) {
      return new FeedbackFailure("Unreachable");
    } catch (InterruptedException stopped) {
      Thread.currentThread().interrupt();
      return new FeedbackFailure("Unreachable");
    } finally {
      response.cancel(true);
    }
  }

  private HttpRequest requestAbout(OwnSentence sentence) {
    return signedRequest.copy().POST(BodyPublishers.ofString(json.write(sentence))).build();
  }

  private FeedbackEnd read(HttpResponse<String> response) {
    return switch (response.statusCode()) {
      case 200 -> json.readAnswer(response.body());
      case 503 -> json.readRefusal(response.body());
      case 401 -> new FeedbackFailure("Unauthorized");
      case 422 -> new FeedbackFailure("SentenceRefused");
      default -> new FeedbackFailure("UnexpectedStatus");
    };
  }
}
