package com.emm.mygame.backend.account.infrastructure.security;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerIdGenerator;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class RandomPlayerIdGenerator implements PlayerIdGenerator {

  @Override
  public PlayerId newId() {
    return new PlayerId(UUID.randomUUID());
  }
}
