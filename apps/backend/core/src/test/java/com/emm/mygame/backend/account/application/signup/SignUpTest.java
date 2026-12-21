package com.emm.mygame.backend.account.application.signup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.EmailAddress;
import com.emm.mygame.backend.account.domain.EmailTakenException;
import com.emm.mygame.backend.account.domain.InMemoryAccountTokenRepository;
import com.emm.mygame.backend.account.domain.InMemoryDomainEventPublisher;
import com.emm.mygame.backend.account.domain.InMemoryPasswordHasher;
import com.emm.mygame.backend.account.domain.InMemoryPlayerIdGenerator;
import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.InMemorySessionRepository;
import com.emm.mygame.backend.account.domain.InMemoryTokenGenerator;
import com.emm.mygame.backend.account.domain.NewPassword;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerSignedUp;
import com.emm.mygame.backend.account.domain.SignedIn;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SignUpTest {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant IN_THIRTY_DAYS = NOW.plus(Duration.ofDays(30));
  private static final PlayerId FIRST_PLAYER = new PlayerId(new UUID(0, 1));
  private static final String PASSWORD = "piedra-y-oro";

  private final InMemoryPasswordHasher passwords = new InMemoryPasswordHasher();
  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();
  private final InMemorySessionRepository sessions = new InMemorySessionRepository();
  private final InMemoryAccountTokenRepository accountTokens = new InMemoryAccountTokenRepository();
  private final InMemoryDomainEventPublisher events = new InMemoryDomainEventPublisher();
  private final SignUp signUp =
      new SignUp(
          passwords,
          new InMemoryPlayerIdGenerator(),
          players,
          new InMemoryTokenGenerator("first-token", "second-token"),
          sessions,
          accountTokens,
          events,
          Clock.fixed(NOW, ZoneOffset.UTC));

  @Test
  void stores_the_player_it_answers_unverified_with_the_email_as_written() {
    SignedIn signedIn = signUpAs("Ana@Example.com");

    var ana = new Player(FIRST_PLAYER, "Ana@Example.com", Scaffold.NONE, 0, null);
    assertThat(signedIn.player()).usingRecursiveComparison().isEqualTo(ana);
    assertThat(players.find(FIRST_PLAYER)).get().usingRecursiveComparison().isEqualTo(ana);
  }

  @Test
  void stores_a_hash_the_password_matches() {
    signUpAs("ana@example.com");

    assertThat(passwords.matches(players.passwordHashOf(FIRST_PLAYER), PASSWORD)).isTrue();
  }

  @Test
  void opens_a_session_of_thirty_days_for_the_first_token() {
    SignedIn signedIn = signUpAs("ana@example.com");

    assertThat(signedIn.token().value()).isEqualTo("first-token");
    assertThat(signedIn.expiresAt()).isEqualTo(IN_THIRTY_DAYS);
    assertThat(
            sessions.renew(
                TokenDigest.of("first-token"), IN_THIRTY_DAYS.minusMillis(1), IN_THIRTY_DAYS))
        .contains(FIRST_PLAYER);
  }

  @Test
  void issues_a_verify_token_of_one_day_for_the_second_token() {
    signUpAs("ana@example.com");

    TokenDigest digest = TokenDigest.of("second-token");
    assertThat(accountTokens.find(digest))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(
            new AccountToken(
                digest, FIRST_PLAYER, AccountTokenKind.VERIFY, NOW.plus(Duration.ofDays(1)), null));
  }

  @Test
  void announces_the_player_with_the_token_of_their_mails_link() {
    signUpAs("Ana@Example.com");

    assertThat(events.published())
        .containsExactly(
            new PlayerSignedUp("Ana@Example.com", Scaffold.NONE, new Token("second-token")));
  }

  @Test
  void refuses_an_email_taken_in_another_letter_case() {
    signUpAs("ana@example.com");

    assertThatThrownBy(() -> signUpAs("aNA@example.com")).isInstanceOf(EmailTakenException.class);
  }

  private SignedIn signUpAs(String email) {
    return signUp.execute(
        new SignUpCommand(EmailAddress.of(email), NewPassword.of(PASSWORD), Scaffold.NONE));
  }
}
