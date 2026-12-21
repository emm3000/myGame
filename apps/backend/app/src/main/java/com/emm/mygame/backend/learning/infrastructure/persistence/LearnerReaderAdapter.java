package com.emm.mygame.backend.learning.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.overview.domain.LearnerReader;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import jakarta.persistence.Tuple;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
@RegisterReflectionForBinding({
  AggregatedCard.class,
  AggregatedBandStart.class,
  AggregatedPlacementScore.class
})
class LearnerReaderAdapter implements LearnerReader {

  private final LearnerJpaRepository learners;
  private final JsonMapper json;

  LearnerReaderAdapter(LearnerJpaRepository learners, JsonMapper json) {
    this.learners = learners;
    this.json = json;
  }

  @Override
  public Optional<StoredLearner> find(PlayerId playerId) {
    return learners.findLearner(playerId.value()).map(this::toDomain);
  }

  private StoredLearner toDomain(Tuple row) {
    return new StoredLearner(
        aggregated(row, "cards", AggregatedCard.class).stream().map(CardMapper::toDomain).toList(),
        List.of(row.get("retained_lesson_ids", String[].class)),
        aggregated(row, "band_starts", AggregatedBandStart.class).stream()
            .map(AggregatedBandStart::toDomain)
            .toList(),
        aggregated(row, "placement_scores", AggregatedPlacementScore.class).stream()
            .map(AggregatedPlacementScore::toDomain)
            .toList(),
        Scaffold.valueOf(row.get("scaffold", String.class).toUpperCase(Locale.ROOT)),
        row.get("scaffold_version", Integer.class));
  }

  private <T> List<T> aggregated(Tuple row, String column, Class<T> type) {
    return json.readerForListOf(type).readValue(row.get(column, String.class));
  }
}
