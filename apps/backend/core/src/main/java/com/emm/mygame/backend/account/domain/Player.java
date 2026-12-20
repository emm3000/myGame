package com.emm.mygame.backend.account.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Instant;
import java.util.Optional;

public class Player {

  private final PlayerId id;
  private final Scaffold scaffold;
  private Instant emailVerifiedAt;

  public Player(PlayerId id, Scaffold scaffold) {
    this(id, scaffold, null);
  }

  public Player(PlayerId id, Scaffold scaffold, Instant emailVerifiedAt) {
    this.id = id;
    this.scaffold = scaffold;
    this.emailVerifiedAt = emailVerifiedAt;
  }

  public void verifyEmail(Instant now) {
    if (emailVerifiedAt == null) {
      emailVerifiedAt = now;
    }
  }

  public PlayerId id() {
    return id;
  }

  public Scaffold scaffold() {
    return scaffold;
  }

  public Optional<Instant> emailVerifiedAt() {
    return Optional.ofNullable(emailVerifiedAt);
  }
}
