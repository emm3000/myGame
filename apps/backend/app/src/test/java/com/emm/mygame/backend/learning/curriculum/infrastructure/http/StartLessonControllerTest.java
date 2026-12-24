package com.emm.mygame.backend.learning.curriculum.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest(properties = "mygame.lessons=classpath:record-lessons/")
@AutoConfigureMockMvc
class StartLessonControllerTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-22T09:00:00Z");
  private static final Instant YESTERDAY = NOW.minus(Duration.ofDays(1));

  @TestBean private Clock clock;

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final CardRepository cards;
  private final BandStartRepository bandStarts;

  StartLessonControllerTest(
      MockMvcTester mvc, JdbcClient jdbc, CardRepository cards, BandStartRepository bandStarts) {
    this.mvc = mvc;
    this.jdbc = jdbc;
    this.cards = cards;
    this.bandStarts = bandStarts;
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  @BeforeEach
  void sign_ana_in() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(jdbc, TokenDigest.of("phone-session"), NOW.plus(Duration.ofDays(1)));
  }

  @Test
  void a_start_answers_the_learner_with_the_cards_and_the_band_it_stored() {
    MvcTestResult started = post("{\"lessonId\":\"lesson-3\"}");

    assertThat(started).hasStatus(200);
    assertThat(started)
        .bodyJson()
        .extractingPath("$.lessons[?(@.isStudied == true)].id")
        .asArray()
        .containsExactly("lesson-3");
    assertThat(started).bodyJson().extractingPath("$.bandLines").asArray().hasSize(1);
  }

  @Test
  void a_start_stores_a_card_for_each_word_it_owed_alone() {
    cards.saveAll(AccountRows.ANA, List.of(entered("word-63", YESTERDAY)));

    assertThat(post("{\"lessonId\":\"lesson-5\"}")).hasStatus(200);

    assertThat(cards.findCards(AccountRows.ANA))
        .containsExactly(entered("word-63", YESTERDAY), entered("word-64", NOW));
  }

  @Test
  void a_start_stores_the_start_of_the_band() {
    assertThat(post("{\"lessonId\":\"lesson-3\"}")).hasStatus(200);

    assertThat(bandStarts.findStarts(AccountRows.ANA))
        .extracting(BandStart::startedAt)
        .containsExactly(NOW);
  }

  @Test
  void a_studied_lesson_is_refused_with_its_kind() {
    cards.saveAll(AccountRows.ANA, List.of(entered("word-62", YESTERDAY)));

    MvcTestResult refused = post("{\"lessonId\":\"lesson-4\"}");

    assertThat(refused).hasStatus(409);
    assertThat(refused).bodyJson().isStrictlyEqualTo("{\"kind\":\"LessonAlreadyStudied\"}");
  }

  @Test
  void a_refused_start_stores_nothing() {
    List<HeldCard> everyWordOfLesson3 =
        Stream.of("word-32", "word-38", "word-48", "word-53", "word-60", "word-61")
            .map(wordId -> entered(wordId, YESTERDAY))
            .toList();
    cards.saveAll(AccountRows.ANA, everyWordOfLesson3);

    assertThat(post("{\"lessonId\":\"lesson-3\"}")).hasStatus(409);

    assertThat(cards.findCards(AccountRows.ANA))
        .containsExactlyInAnyOrderElementsOf(everyWordOfLesson3);
    assertThat(bandStarts.findStarts(AccountRows.ANA)).isEmpty();
  }

  @Test
  void a_lesson_the_curriculum_lacks_is_refused_with_no_body() {
    assertThat(post("{\"lessonId\":\"lesson-999\"}")).hasStatus(404).body().isEmpty();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"lessonId\":1}",
        "{\"lessonId\":null}",
        "{\"lessonId\":\"\"}",
        "{}",
        "null",
        "{\"lessonId\":\"lesson-3\",\"band\":1}"
      })
  void a_malformed_body_is_refused_with_no_body(String body) {
    assertThat(post(body)).hasStatus(400).body().isEmpty();
  }

  private static HeldCard entered(String wordId, Instant enteredAt) {
    return new HeldCard(wordId, new EnteredCard(enteredAt));
  }

  private MvcTestResult post(String body) {
    return mvc.post()
        .uri("/lessons")
        .header(HttpHeaders.AUTHORIZATION, "Bearer phone-session")
        .contentType(MediaType.APPLICATION_JSON)
        .content(body)
        .exchange();
  }
}
