package com.emm.mygame.backend.account.application.signin;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.application.resetpassword.ResetPassword;
import com.emm.mygame.backend.account.application.resetpassword.ResetPasswordCommand;
import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.InMemoryPasswordHasher;
import com.emm.mygame.backend.account.domain.NewPassword;
import com.emm.mygame.backend.account.domain.PasswordHash;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
@AutoConfigureMockMvc
class SignInRaceTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Duration SECOND_ENDS_WITHIN = Duration.ofSeconds(10);
  private static final Answer REFUSED = new Answer(401, false);

  @TestBean private Clock clock;

  private final MockMvcTester mvc;
  private final ResetPassword resetPassword;
  private final HookedHasher passwords;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  SignInRaceTest(
      MockMvcTester mvc,
      ResetPassword resetPassword,
      HookedHasher passwords,
      JdbcClient jdbc,
      TransactionOperations transactions) {
    this.mvc = mvc;
    this.resetPassword = resetPassword;
    this.passwords = passwords;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  @TestConfiguration
  static class HookedPasswords {

    @Bean
    @Primary
    HookedHasher hookedHasher() {
      return new HookedHasher();
    }
  }

  static class HookedHasher extends InMemoryPasswordHasher {

    private Runnable afterCheck = () -> {};

    @Override
    public boolean matches(PasswordHash stored, String password) {
      boolean isMatch = super.matches(stored, password);
      afterCheck.run();
      return isMatch;
    }
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  @BeforeEach
  void send_ana_a_reset_link(
      @Autowired PlayerRepository players, @Autowired AccountTokenRepository accountTokens) {
    AccountRows.clear(jdbc);
    passwords.afterCheck = () -> {};
    var ana = new Player(AccountRows.ANA, "ana@example.com", Scaffold.ES, 0, null);
    players.add(ana, passwords.hashOf("piedra-y-oro"), NOW);
    accountTokens.save(
        AccountToken.issuedAt(
            NOW, TokenDigest.of("reset-link-token"), AccountRows.ANA, AccountTokenKind.RESET));
  }

  @ParameterizedTest
  @ValueSource(strings = {"/auth/sign-in", "/auth/sign-in/native"})
  void refuses_the_old_password_when_a_reset_commits_after_the_check(String route) {
    passwords.afterCheck = this::reset;

    Answer signedIn = signInWithTheOldPassword(route);

    assertThat(new RaceEnd(signedIn, openSessions())).isEqualTo(new RaceEnd(REFUSED, 0));
  }

  @ParameterizedTest
  @ValueSource(strings = {"/auth/sign-in", "/auth/sign-in/native"})
  void refuses_the_old_password_when_a_reset_is_under_way(String route) {
    Race<Answer> race = race(this::reset, () -> signInWithTheOldPassword(route));

    assertThat(race.second()).succeedsWithin(SECOND_ENDS_WITHIN);
    assertThat(new RaceEnd(race.second().join(), openSessions()))
        .isEqualTo(new RaceEnd(REFUSED, 0));
    assertThatItWaitedForThePlayer(race);
  }

  @ParameterizedTest
  @ValueSource(strings = {"/auth/sign-in", "/auth/sign-in/native"})
  void leaves_no_session_open_when_a_reset_starts_during_the_sign_in(String route) {
    Race<Void> race =
        race(
            () -> assertThat(signInWithTheOldPassword(route).status()).isEqualTo(200),
            () -> {
              reset();
              return null;
            });

    assertThat(race.second()).succeedsWithin(SECOND_ENDS_WITHIN);
    assertThat(openSessions()).isZero();
    assertThatItWaitedForThePlayer(race);
  }

  private <T> Race<T> race(Runnable first, Supplier<T> contender) {
    return transactions.execute(_ -> {
      first.run();
      CompletableFuture<T> second = CompletableFuture.supplyAsync(contender);
      return new Race<>(second, statementWaitingOnALockBefore(second));
    });
  }

  private static void assertThatItWaitedForThePlayer(Race<?> race) {
    assertThat(race.waitingStatement())
        .get()
        .asString()
        .contains(" from players ", " for no key update");
  }

  private void reset() {
    resetPassword.execute(
        new ResetPasswordCommand("reset-link-token", NewPassword.of("acero-y-trigo")));
  }

  private Answer signInWithTheOldPassword(String route) {
    MockHttpServletResponse response =
        mvc.post()
            .uri(route)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"Ana@example.com\",\"password\":\"piedra-y-oro\"}")
            .exchange()
            .getResponse();
    return new Answer(response.getStatus(), response.containsHeader(HttpHeaders.SET_COOKIE));
  }

  private int openSessions() {
    return jdbc.sql("select count(*) from sessions").query(Integer.class).single();
  }

  private record Answer(int status, boolean hasCookie) {}

  private record RaceEnd(Answer signIn, int openSessions) {}

  private record Race<T>(CompletableFuture<T> second, Optional<String> waitingStatement) {}
}
