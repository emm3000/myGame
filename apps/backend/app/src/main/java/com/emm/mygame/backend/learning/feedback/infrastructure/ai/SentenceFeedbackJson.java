package com.emm.mygame.backend.learning.feedback.infrastructure.ai;

import com.emm.mygame.backend.learning.feedback.domain.FeedbackEnd;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackFailure;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentence;
import java.util.Optional;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class SentenceFeedbackJson {

  private final JsonMapper json;

  SentenceFeedbackJson(JsonMapper json) {
    this.json = json;
  }

  String write(OwnSentence sentence) {
    return json.writeValueAsString(new SentenceFeedbackRequest(sentence.text()));
  }

  FeedbackEnd readAnswer(String body) {
    Optional<FeedbackEnd> answer =
        fitTo(ServiceAnswer.class, parse(body)).map(ServiceAnswer::toDomain);
    return answer.orElseGet(() -> new FeedbackFailure("OffSchema"));
  }

  FeedbackEnd readRefusal(String body) {
    String failure =
        fitTo(ServiceRefusal.class, parse(body)).map(ServiceRefusal::failure).orElse("Unavailable");
    return new FeedbackFailure(failure);
  }

  private JsonNode parse(String body) {
    return json.readValue(body, JsonNode.class);
  }

  private <T> Optional<T> fitTo(Class<T> schema, JsonNode body) {
    if (!body.isObject()) {
      return Optional.empty();
    }
    try {
      T fitted =
          json.readerFor(schema)
              .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
              .with(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
              .readValue(body);
      return Optional.of(fitted);
    } catch (DatabindException offSchema) {
      return Optional.empty();
    }
  }
}
