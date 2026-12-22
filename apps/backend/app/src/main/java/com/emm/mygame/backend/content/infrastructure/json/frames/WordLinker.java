package com.emm.mygame.backend.content.infrastructure.json.frames;

import java.util.Optional;

@FunctionalInterface
interface WordLinker {

  Optional<String> findWordId(String form, int startsAt);
}
