package com.emm.mygame.backend.account.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Instant;
import java.util.Optional;

public class Player {

  private final PlayerId id;
  private final String email;
  private final Scaffold scaffold;
  private final int scaffoldVersion;
  private Instant emailVerifiedAt;

  public Player(
      PlayerId id, String email, Scaffold scaffold, int scaffoldVersion, Instant emailVerifiedAt) {
    this.id = id;
    this.email = email;
    this.scaffold = scaffold;
    this.scaffoldVersion = scaffoldVersion;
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

  public String email() {
    return email;
  }

  public Scaffold scaffold() {
    return scaffold;
  }

  public int scaffoldVersion() {
    return scaffoldVersion;
  }

  public Optional<Instant> emailVerifiedAt() {
    return Optional.ofNullable(emailVerifiedAt);
  }
}
