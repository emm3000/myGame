package com.emm.mygame.backend.account.domain;

import java.net.URI;

public record WebUrl(String value) {

  public WebUrl {
    URI url = URI.create(value);
    boolean isWeb = "http".equals(url.getScheme()) || "https".equals(url.getScheme());
    if (!isWeb || url.getHost() == null) {
      throw new IllegalArgumentException("not an http:// or https:// URL with a host");
    }
    value = value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
  }
}
