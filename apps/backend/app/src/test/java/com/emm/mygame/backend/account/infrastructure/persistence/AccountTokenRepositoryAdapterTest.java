package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.AccountTokenRepositoryContractTest;
import com.emm.mygame.backend.account.domain.PlayerId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class AccountTokenRepositoryAdapterTest extends SharedPostgres {

  private final AccountTokenRepository accountTokens;
  private final JdbcClient jdbc;

  AccountTokenRepositoryAdapterTest(AccountTokenRepository accountTokens, JdbcClient jdbc) {
    this.accountTokens = accountTokens;
    this.jdbc = jdbc;
  }

  @BeforeEach
  void clear_the_accounts() {
    AccountRows.clear(jdbc);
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
