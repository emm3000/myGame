package com.emm.mygame.backend.account.domain;

import com.emm.mygame.backend.learning.scaffold.domain.ChromeProgress;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class InMemoryChromeProgressReader implements ChromeProgressReader {

  private final Map<PlayerId, Set<String>> heldWordIds = new HashMap<>();
  private final Map<PlayerId, Set<String>> retainedLessonIds = new HashMap<>();

  public void holdCard(PlayerId playerId, String wordId) {
    heldWordIds.computeIfAbsent(playerId, _ -> new HashSet<>()).add(wordId);
  }

  public void retainLesson(PlayerId playerId, String lessonId) {
    retainedLessonIds.computeIfAbsent(playerId, _ -> new HashSet<>()).add(lessonId);
  }

  @Override
  public ChromeProgress findProgress(PlayerId playerId) {
    return new ChromeProgress(
        heldWordIds.getOrDefault(playerId, Set.of()),
        retainedLessonIds.getOrDefault(playerId, Set.of()));
  }
}
