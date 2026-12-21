package com.emm.mygame.backend.account.domain;

public record MailWording(String subject, String text) {

  @Override
  public String toString() {
    return "MailWording[subject=" + subject + ", text=redacted]";
  }
}
