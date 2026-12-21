package com.emm.mygame.backend.account.domain;

public record Mail(String to, String subject, String text) {

  @Override
  public String toString() {
    return "Mail[subject=" + subject + ", to=redacted, text=redacted]";
  }
}
