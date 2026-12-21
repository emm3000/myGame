package com.emm.mygame.backend.account.mail.domain;

public record Mail(String to, String subject, String text) {

  @Override
  public String toString() {
    return "Mail[subject=" + subject + ", to=redacted, text=redacted]";
  }
}
