package com.emm.mygame.backend.learning.memory.domain;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

record FsrsCases(List<FsrsChain> chains) {

  static FsrsCases printed() {
    JsonMapper mapper =
        JsonMapper.builder().enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS).build();
    try (InputStream file = FsrsCases.class.getResourceAsStream("/fsrs-cases.json")) {
      return mapper.readValue(file, FsrsCases.class);
    } catch (IOException unreadable) {
      throw new UncheckedIOException(unreadable);
    }
  }

  FsrsChain chain(String name) {
    return chains.stream().filter(chain -> chain.name().equals(name)).findFirst().orElseThrow();
  }
}
