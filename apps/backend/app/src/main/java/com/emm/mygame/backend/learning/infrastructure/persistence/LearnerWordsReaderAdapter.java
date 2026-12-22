package com.emm.mygame.backend.learning.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.learning.words.domain.CardWithReviews;
import com.emm.mygame.backend.learning.words.domain.LearnerWordsReader;
import com.emm.mygame.backend.learning.words.domain.LoggedRating;
import com.emm.mygame.backend.learning.words.domain.StoredLearnerWords;
import jakarta.persistence.Tuple;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
@RegisterReflectionForBinding({AggregatedCard.class, AggregatedReview.class})
class LearnerWordsReaderAdapter implements LearnerWordsReader {

  private final LearnerWordsJpaRepository learnerWords;
  private final JsonMapper json;

  LearnerWordsReaderAdapter(LearnerWordsJpaRepository learnerWords, JsonMapper json) {
    this.learnerWords = learnerWords;
    this.json = json;
  }

  @Override
  public Optional<StoredLearnerWords> find(PlayerId playerId, int reviewsPerWord) {
    return learnerWords.findLearnerWords(playerId.value(), reviewsPerWord).map(this::toDomain);
  }

  private StoredLearnerWords toDomain(Tuple row) {
    Map<String, List<LoggedRating>> reviewsByWord =
        aggregated(row, "latest_reviews", AggregatedReview.class).stream()
            .collect(
                Collectors.groupingBy(
                    AggregatedReview::wordId,
                    Collectors.mapping(AggregatedReview::toDomain, Collectors.toList())));
    return new StoredLearnerWords(
        Scaffold.valueOf(row.get("scaffold", String.class).toUpperCase(Locale.ROOT)),
        aggregated(row, "cards", AggregatedCard.class).stream()
            .map(CardMapper::toDomain)
            .map(held -> withReviews(held, reviewsByWord))
            .toList());
  }

  private static CardWithReviews withReviews(
      HeldCard held, Map<String, List<LoggedRating>> reviewsByWord) {
    return new CardWithReviews(held, reviewsByWord.getOrDefault(held.wordId(), List.of()));
  }

  private <T> List<T> aggregated(Tuple row, String column, Class<T> type) {
    return json.readerForListOf(type).readValue(row.get(column, String.class));
  }
}
