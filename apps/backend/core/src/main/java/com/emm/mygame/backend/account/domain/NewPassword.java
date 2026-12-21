package com.emm.mygame.backend.account.domain;

public final class NewPassword {

  private static final int MINIMUM_CODE_POINTS = 8;

  private final String value;

  private NewPassword(String value) {
    this.value = value;
  }

  public static NewPassword of(String written) {
    if (written.codePointCount(0, written.length()) < MINIMUM_CODE_POINTS) {
      throw new WeakPasswordException();
    }
    return new NewPassword(written);
  }

  public String value() {
    return value;
  }

  @Override
  public String toString() {
    return "NewPassword[value=redacted]";
  }
}
