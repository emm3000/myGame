package com.emm.mygame.backend.content.infrastructure.json;

import java.util.Optional;

@FunctionalInterface
interface WordLinker {

  Optional<String> wordIdOf(String form, int startsAt);
}
