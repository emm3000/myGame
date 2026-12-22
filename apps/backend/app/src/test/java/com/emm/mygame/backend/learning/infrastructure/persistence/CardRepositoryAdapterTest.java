package com.emm.mygame.backend.learning.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.CardRepositoryContractTest;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.IntStream;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
class CardRepositoryAdapterTest extends SharedPostgres {

  private static final List<String> STATEMENTS = new CopyOnWriteArrayList<>();

  private final CardRepository cards;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  CardRepositoryAdapterTest(
      CardRepository cards, JdbcClient jdbc, TransactionOperations transactions) {
    this.cards = cards;
    this.jdbc = jdbc;
    this.transactions = transactions;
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
  void orders_two_words_apart_from_the_databases_collation() {
    var card = new EnteredCard(Instant.parse("2026-12-20T08:00:00Z"));
    cards.saveAll(
        AccountRows.ANA, List.of(new HeldCard("april", card), new HeldCard("Monday", card)));

    assertThat(jdbc.sql("select word_id from cards order by word_id").query(String.class).list())
        .containsExactly("april", "Monday");
    assertThat(cards.findCards(AccountRows.ANA))
        .extracting(HeldCard::wordId)
        .containsExactly("Monday", "april");
  }

  @Test
  void saves_the_cards_of_a_lesson_with_one_statement() {
    var card = new EnteredCard(Instant.parse("2026-12-20T08:00:00Z"));
    List<HeldCard> lesson =
        IntStream.rangeClosed(1, 40).mapToObj(n -> new HeldCard("word-" + n, card)).toList();
    STATEMENTS.clear();

    cards.saveAll(AccountRows.ANA, lesson);

    assertThat(STATEMENTS).singleElement().asString().startsWith("insert into cards");
    assertThat(cards.findCards(AccountRows.ANA)).hasSize(40);
  }

  @Test
  void stores_no_digit_below_the_millisecond() {
    var memory =
        new RecalledMemory(
            46.3169, 2.0975, Instant.parse("2026-12-20T08:00:00.123999Z"), MemoryRating.GOOD);
    var card = new CardInReview(Instant.parse("2026-12-01T08:00:00.456999Z"), memory, true);

    cards.saveAll(AccountRows.ANA, List.of(new HeldCard("school", card)));

    assertThat(
            jdbc.sql(
                    """
                    select unnest(array[entered_at, last_review_at, retained_at]) from cards
                    """)
                .query(Timestamp.class)
                .list())
        .extracting(Timestamp::toInstant)
        .containsExactly(
            Instant.parse("2026-12-01T08:00:00.456Z"),
            Instant.parse("2026-12-20T08:00:00.123Z"),
            Instant.parse("2026-12-20T08:00:00.123Z"));
  }

  @Test
  void reads_a_stored_instant_without_its_digits_below_the_millisecond() {
    storeRow(
        "'review', null, 46.3169, 2.0975, '2026-12-20T08:00:00.123999Z', 'good', "
            + "'2026-12-01T08:00:00.456999Z', '2026-12-20T08:00:00.123999Z'");

    var memory =
        new RecalledMemory(
            46.3169, 2.0975, Instant.parse("2026-12-20T08:00:00.123Z"), MemoryRating.GOOD);
    assertThat(cards.findCards(AccountRows.ANA))
        .containsExactly(
            new HeldCard(
                "school",
                new CardInReview(Instant.parse("2026-12-01T08:00:00.456Z"), memory, true)));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "'learning', 7, null, null, null, null, '2026-12-20T08:00:00Z', null",
        "'learning', 0, null, null, null, null, '2026-12-20T08:00:00Z', '2026-12-20T08:00:00Z'",
        "'learning', 1, 46.3169, 5, '2026-12-20T08:00:00Z', 'good', '2026-12-20T08:00:00Z', '2026-12-20T08:00:00Z'",
        "'review', null, 'Infinity', 5, '2026-12-20T08:00:00Z', 'good', '2026-12-20T08:00:00Z', null"
      })
  void refuses_a_row_no_card_can_be_without_naming_its_values(String columns) {
    storeRow(columns);

    assertThatThrownBy(() -> cards.findCards(AccountRows.ANA))
        .isInstanceOf(RuntimeException.class)
        .message()
        .doesNotContain("school", "7", "2026", "Infinity", AccountRows.ANA.value().toString());
  }

  @Test
  void reads_the_saved_card_again_in_the_transaction_that_replaced_it() {
    var entered = new EnteredCard(Instant.parse("2026-12-20T08:00:00Z"));
    var enteredLater = new EnteredCard(Instant.parse("2026-12-21T08:00:00Z"));
    cards.saveAll(AccountRows.ANA, List.of(new HeldCard("school", entered)));

    List<HeldCard> readAgain =
        transactions.execute(_ -> {
          cards.findCards(AccountRows.ANA);
          cards.saveAll(AccountRows.ANA, List.of(new HeldCard("school", enteredLater)));
          return cards.findCards(AccountRows.ANA);
        });

    assertThat(readAgain).containsExactly(new HeldCard("school", enteredLater));
  }

  private void storeRow(String columns) {
    jdbc.sql("insert into cards values (?, 'school', " + columns + ")")
        .param(AccountRows.ANA.value())
        .update();
  }

  @Nested
  class OnPostgres extends CardRepositoryContractTest {

    @BeforeEach
    void register_bruno() {
      AccountRows.register(jdbc, BRUNO);
    }

    @Override
    protected CardRepository cards() {
      return cards;
    }
  }
}
