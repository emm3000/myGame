package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public abstract class SessionRepositoryContractTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final PlayerId LUIS = new PlayerId(new UUID(0, 2));
  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant EXPIRY = NOW.plus(Duration.ofDays(1));
  private static final Instant JUST_BEFORE_EXPIRY = EXPIRY.minusMillis(1);
  private static final Instant RENEWED_EXPIRY = NOW.plus(Duration.ofDays(7));
  private static final TokenDigest ANAS_PHONE = TokenDigest.of("anas-phone-session");
  private static final TokenDigest ANAS_LAPTOP = TokenDigest.of("anas-laptop-session");
  private static final TokenDigest LUIS_PHONE = TokenDigest.of("luis-phone-session");

  protected abstract SessionRepository sessions();

  protected abstract void register(PlayerId id);

  @BeforeEach
  void open_three_sessions() {
    register(ANA);
    register(LUIS);
    sessions().open(new Session(ANAS_PHONE, ANA, EXPIRY));
    sessions().open(new Session(ANAS_LAPTOP, ANA, EXPIRY));
    sessions().open(new Session(LUIS_PHONE, LUIS, EXPIRY));
  }

  @Test
  void a_renewal_just_before_the_expiry_answers_the_player_of_the_session() {
    assertThat(sessions().renew(ANAS_PHONE, JUST_BEFORE_EXPIRY, RENEWED_EXPIRY)).contains(ANA);
  }

  @Test
  void refuses_to_renew_a_session_at_its_expiry() {
    assertThat(sessions().renew(ANAS_PHONE, EXPIRY, RENEWED_EXPIRY)).isEmpty();
  }

  @Test
  void a_renewed_session_outlives_its_first_expiry() {
    sessions().renew(ANAS_PHONE, NOW, RENEWED_EXPIRY);

    assertThat(sessions().renew(ANAS_PHONE, EXPIRY, RENEWED_EXPIRY)).contains(ANA);
  }

  @Test
  void a_renewal_moves_the_expiry_of_no_other_session() {
    sessions().renew(ANAS_PHONE, NOW, RENEWED_EXPIRY);

    assertThat(sessions().renew(ANAS_LAPTOP, EXPIRY, RENEWED_EXPIRY)).isEmpty();
  }

  @Test
  void refuses_to_renew_a_closed_session() {
    sessions().close(ANAS_PHONE);

    assertThat(sessions().renew(ANAS_PHONE, NOW, RENEWED_EXPIRY)).isEmpty();
  }

  @Test
  void closing_a_session_leaves_the_players_other_one_open() {
    sessions().close(ANAS_PHONE);

    assertThat(sessions().renew(ANAS_LAPTOP, NOW, RENEWED_EXPIRY)).contains(ANA);
  }

  @Test
  void closing_the_sessions_of_a_player_closes_every_one() {
    sessions().closeSessionsOf(ANA);

    assertThat(sessions().renew(ANAS_PHONE, NOW, RENEWED_EXPIRY)).isEmpty();
    assertThat(sessions().renew(ANAS_LAPTOP, NOW, RENEWED_EXPIRY)).isEmpty();
  }

  @Test
  void closing_the_sessions_of_a_player_leaves_another_players_open() {
    sessions().closeSessionsOf(ANA);

    assertThat(sessions().renew(LUIS_PHONE, NOW, RENEWED_EXPIRY)).contains(LUIS);
  }
}
