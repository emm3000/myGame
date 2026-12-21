package com.emm.mygame.backend.account.domain;

public final class EmailAddress {

  // https://github.com/colinhacks/zod/blob/v4.6.5/packages/zod/src/v4/core/regexes.ts
  public static final String PATTERN =
      "^(?:[A-Za-z0-9_'+\\-]+\\.)*+[A-Za-z0-9_'+\\-]*[A-Za-z0-9_+-]"
          + "@(?:[A-Za-z0-9][A-Za-z0-9\\-]*\\.)++[A-Za-z]{2,}$";

  private EmailAddress() {}
}
