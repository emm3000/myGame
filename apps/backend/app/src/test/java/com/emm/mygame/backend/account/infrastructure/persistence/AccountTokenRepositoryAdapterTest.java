package com.emm.mygame.backend.account.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.AccountTokenRepositoryContractTest;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.TokenDigest;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
class AccountTokenRepositoryAdapterTest extends SharedPostgres {

  private static final Instant DAWN = Instant.parse("2026-12-20T08:00:00Z");

  private final AccountTokenRepository accountTokens;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  AccountTokenRepositoryAdapterTest(
      AccountTokenRepository accountTokens, JdbcClient jdbc, TransactionOperations transactions) {
    this.accountTokens = accountTokens;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  @BeforeEach
  void clear_the_accounts() {
    AccountRows.clear(jdbc);
  }

  @Test
  void a_token_issued_inside_a_transaction_replaces_the_earlier_one() {
    AccountRows.register(jdbc, AccountRows.ANA, "es");
    accountTokens.save(verifyToken("earlier-link-token"));

    transactions.executeWithoutResult(
        _ -> accountTokens.issue(verifyToken("fresh-link-token"), DAWN));

    assertThat(jdbc.sql("select token_digest from account_tokens").query(String.class).list())
        .containsExactly(TokenDigest.of("fresh-link-token").value());
  }

  private static AccountToken verifyToken(String token) {
    return AccountToken.issuedAt(
        DAWN, TokenDigest.of(token), AccountRows.ANA, AccountTokenKind.VERIFY);
  }

  @Nested
  class OnPostgres extends AccountTokenRepositoryContractTest {

    @Override
    protected AccountTokenRepository accountTokens() {
      return accountTokens;
    }

    @Override
    protected void register(PlayerId id) {
      AccountRows.register(jdbc, id, "es");
    }
  }
}
