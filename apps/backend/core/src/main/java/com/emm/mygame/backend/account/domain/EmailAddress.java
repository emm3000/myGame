package com.emm.mygame.backend.account.domain;

public final class EmailAddress {

  // https://github.com/colinhacks/zod/blob/v4.6.5/packages/zod/src/v4/core/regexes.ts
  public static final String PATTERN =
      "^(?:[A-Za-z0-9_'+\\-]+\\.)*+[A-Za-z0-9_'+\\-]*[A-Za-z0-9_+-]"
          + "@(?:[A-Za-z0-9][A-Za-z0-9\\-]*\\.)++[A-Za-z]{2,}$";

  private final String value;

  private EmailAddress(String value) {
    this.value = value;
  }

  public static EmailAddress of(String written) {
    if (!written.matches(PATTERN)) {
      throw new MalformedEmailException();
    }
    return new EmailAddress(written);
  }

  public String value() {
    return value;
  }

  @Override
  public String toString() {
    return "EmailAddress[value=redacted]";
  }
}
