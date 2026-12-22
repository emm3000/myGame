package com.emm.mygame.backend.learning.reviews.application.serveduereviews;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(properties = "mygame.lessons=classpath:record-lessons/")
class ServeDueReviewsStatementsTest extends SharedPostgres {

  private static final List<String> STATEMENTS = new CopyOnWriteArrayList<>();
  private static final Instant LONG_AGO = Instant.parse("2026-11-10T09:00:00Z");

  private final ServeDueReviews serveDueReviews;
  private final CardRepository cards;
  private final JdbcClient jdbc;

  ServeDueReviewsStatementsTest(
      ServeDueReviews serveDueReviews, CardRepository cards, JdbcClient jdbc) {
    this.serveDueReviews = serveDueReviews;
    this.cards = cards;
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
  void register_ana() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
  }

  @Test
  void the_first_read_of_several_due_words_takes_four_statements() {
    makeDue("word-38", "word-32", "word-60", "word-53", "word-48", "word-61");

    assertThat(statementsOfOneRead(6))
        .satisfiesExactly(
            sql -> assertThat(sql).contains(" from players ", " for no key update"),
            sql -> assertThat(sql).contains("placement_scores"),
            sql -> assertThat(sql).startsWith("select ").contains(" from pending_reviews "),
            sql -> assertThat(sql).startsWith("insert into pending_reviews"));
  }

  @Test
  void a_read_with_nothing_new_to_show_sends_no_insert() {
    makeDue("word-38", "word-32");
    statementsOfOneRead(2);

    assertThat(statementsOfOneRead(2)).hasSize(3).noneMatch(sql -> sql.startsWith("insert"));
  }

  private void makeDue(String... wordIds) {
    cards.saveAll(
        AccountRows.ANA,
        Stream.of(wordIds).map(wordId -> new HeldCard(wordId, new EnteredCard(LONG_AGO))).toList());
  }

  private List<String> statementsOfOneRead(int expectedDueCount) {
    STATEMENTS.clear();
    DueReviews reviews = serveDueReviews.execute(new ServeDueReviewsCommand(AccountRows.ANA));
    List<String> sent = List.copyOf(STATEMENTS);
    assertThat(reviews.due()).hasSize(expectedDueCount);
    return sent;
  }
}
