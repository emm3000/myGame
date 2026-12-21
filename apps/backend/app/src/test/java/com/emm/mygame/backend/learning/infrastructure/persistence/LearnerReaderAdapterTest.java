package com.emm.mygame.backend.learning.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.overview.domain.LearnerReader;
import com.emm.mygame.backend.learning.overview.domain.LearnerReaderContractTest;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.retention.domain.RetainedLesson;
import com.emm.mygame.backend.learning.retention.domain.RetainedLessonRepository;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class LearnerReaderAdapterTest extends SharedPostgres {

  private static final List<String> STATEMENTS = new CopyOnWriteArrayList<>();

  private final LearnerReader learners;
  private final JdbcClient jdbc;

  LearnerReaderAdapterTest(LearnerReader learners, JdbcClient jdbc) {
    this.learners = learners;
    this.jdbc = jdbc;
  }

  @TestConfiguration
  static class RecordedStatements {

    @Bean
    HibernatePropertiesCustomizer recordStatements() {
      StatementInspector inspector =
          sql -> {
            STATEMENTS.add(sql);
            return sql;
          };
      return properties -> properties.put(JdbcSettings.STATEMENT_INSPECTOR, inspector);
    }
  }

  @BeforeEach
  void clear_the_players() {
    AccountRows.clear(jdbc);
  }

  @Test
  void reads_a_learner_with_one_statement() {
    storeRowsWithMicroseconds();
    STATEMENTS.clear();

    StoredLearner learner = learners.find(AccountRows.ANA).orElseThrow();

    assertThat(STATEMENTS).hasSize(1);
    assertThat(learner.cards()).hasSize(1);
    assertThat(learner.retainedLessonIds()).hasSize(1);
    assertThat(learner.bandStarts()).hasSize(1);
    assertThat(learner.placementScores()).hasSize(1);
  }

  @Test
  void reads_every_instant_without_its_digits_below_the_millisecond() {
    storeRowsWithMicroseconds();

    var memory =
        new RecalledMemory(
            46.3169, 2.0975, Instant.parse("2026-12-20T08:00:00.123Z"), MemoryRating.GOOD);
    var card = new CardInReview(Instant.parse("2026-12-01T08:00:00.456Z"), memory, true);
    assertThat(learners.find(AccountRows.ANA))
        .contains(
            new StoredLearner(
                List.of(new HeldCard("school", card)),
                List.of("lesson-1"),
                List.of(new BandStart(Band.ONE, Instant.parse("2026-12-02T08:00:00.789Z"))),
                List.of(
                    new PlacementScore(Band.ONE, 30, Instant.parse("2026-12-03T08:00:00.321Z"))),
                Scaffold.ES,
                0));
  }

  @Test
  void orders_words_with_lessons_apart_from_the_databases_collation() {
    AccountRows.register(jdbc, AccountRows.ANA);
    jdbc.sql(
            """
            insert into cards (player_id, word_id, state, step, entered_at)
            select :playerId, word_id, 'learning', 0, '2026-12-20T08:00:00Z'
            from unnest(array['april', 'Monday']) as word_id
            """)
        .param("playerId", AccountRows.ANA.value())
        .update();
    jdbc.sql(
            """
            insert into retained_lessons
            select :playerId, lesson_id, '2026-12-20T08:00:00Z'
            from unnest(array['lesson-a', 'lesson-B']) as lesson_id
            """)
        .param("playerId", AccountRows.ANA.value())
        .update();

    StoredLearner learner = learners.find(AccountRows.ANA).orElseThrow();

    assertThat(jdbc.sql("select word_id from cards order by word_id").query(String.class).list())
        .containsExactly("april", "Monday");
    assertThat(learner.cards()).extracting(HeldCard::wordId).containsExactly("Monday", "april");
    assertThat(learner.retainedLessonIds()).containsExactly("lesson-B", "lesson-a");
  }

  @Test
  void refuses_a_card_no_memory_can_be_without_naming_its_values() {
    AccountRows.register(jdbc, AccountRows.ANA);
    jdbc.sql(
            """
            insert into cards (player_id, word_id, state, step, entered_at)
            values (?, 'school', 'learning', 7, '2026-12-20T08:00:00Z')
            """)
        .param(AccountRows.ANA.value())
        .update();

    assertThatThrownBy(() -> learners.find(AccountRows.ANA))
        .isInstanceOf(RuntimeException.class)
        .message()
        .contains("is not as it entered")
        .doesNotContain("school", "7", "2026", AccountRows.ANA.value().toString());
  }

  private void storeRowsWithMicroseconds() {
    AccountRows.register(jdbc, AccountRows.ANA);
    for (String row :
        List.of(
            "cards values (?, 'school', 'review', null, 46.3169, 2.0975, "
                + "'2026-12-20T08:00:00.123999Z', 'good', '2026-12-01T08:00:00.456999Z', "
                + "'2026-12-20T08:00:00.123999Z')",
            "retained_lessons values (?, 'lesson-1', '2026-12-20T08:00:00.123999Z')",
            "band_starts values (?, 1, '2026-12-02T08:00:00.789999Z')",
            "placements values (?, 'taken', '2026-12-03T08:00:00Z')",
            "placement_scores values (?, 1, 30, '2026-12-03T08:00:00.321999Z')")) {
      jdbc.sql("insert into " + row).param(AccountRows.ANA.value()).update();
    }
  }

  @Nested
  class OnPostgres extends LearnerReaderContractTest {

    private static final Instant STORED_AT = Instant.parse("2026-12-20T08:00:00Z");

    private final CardRepository cards;
    private final RetainedLessonRepository retainedLessons;
    private final BandStartRepository bandStarts;
    private final PlacementRepository placements;

    OnPostgres(
        CardRepository cards,
        RetainedLessonRepository retainedLessons,
        BandStartRepository bandStarts,
        PlacementRepository placements) {
      this.cards = cards;
      this.retainedLessons = retainedLessons;
      this.bandStarts = bandStarts;
      this.placements = placements;
    }

    @Override
    protected LearnerReader learners() {
      return learners;
    }

    @Override
    protected void store(PlayerId playerId, StoredLearner learner) {
      AccountRows.register(
          jdbc,
          new Player(
              playerId,
              playerId.value() + "@example.com",
              learner.scaffold(),
              learner.scaffoldVersion(),
              null));
      cards.saveAll(playerId, learner.cards());
      learner
          .retainedLessonIds()
          .forEach(id -> retainedLessons.addIfAbsent(playerId, new RetainedLesson(id, STORED_AT)));
      learner.bandStarts().forEach(start -> bandStarts.addIfAbsent(playerId, start));
      placements.add(playerId, new TakenPlacement(STORED_AT, List.of(), learner.placementScores()));
    }
  }
}
