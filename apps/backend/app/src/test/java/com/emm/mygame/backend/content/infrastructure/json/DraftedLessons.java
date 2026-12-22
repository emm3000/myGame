package com.emm.mygame.backend.content.infrastructure.json;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

class DraftedLessons {

  private final List<String> rows = new ArrayList<>();
  private final List<String> entries = new ArrayList<>();
  private final List<String> chromeLessonIds = new ArrayList<>();
  private final List<String> laterLessonIds = new ArrayList<>();
  private final LessonFolder folder;

  DraftedLessons(Path path) {
    this.folder = new LessonFolder(path);
    addEntry("word-off-the-list", "doorbell", "timbre", "a button you press at a door");
    addChromeLessonOf("word-off-the-list");
  }

  void addRow(Band band, String headword) {
    int rank = band.ordinal() * 1000 + rows.size() + 1;
    rows.add("%s,%d,50.5,40".formatted(headword, rank));
  }

  void addEntry(String id, String lemma, String gloss, String definition) {
    entries.add(
        """
        {
          "id": "%s",
          "lemma": "%s",
          "partOfSpeech": "noun",
          "frames": [{ "frame": "It is here.", "gappedFrame": "It is ____." }],
          "gloss": { "es": "%s" },
          "definition": "%s"
        }
        """
            .formatted(id, lemma, gloss, definition));
  }

  void addChromeLessonOf(String wordId) {
    chromeLessonIds.add(lessonOf(wordId));
  }

  String addLaterLessonOf(String wordId) {
    String lessonId = lessonOf(wordId);
    laterLessonIds.add(lessonId);
    return lessonId;
  }

  LessonFiles read() {
    List<String> lessonIds = new ArrayList<>(chromeLessonIds);
    lessonIds.addAll(laterLessonIds);
    write(
        "curriculum.json",
        """
        {
          "chromeLessonCount": %d,
          "lessonIds": [%s],
          "keepGoing": { "wordsPerRead": 10, "secondsBeforeDue": 86400 },
          "keptSecondsBeforeDue": 28800,
          "wordsToWorkOn": { "misses": 2, "lastReviews": 6, "wordsPerRead": 10 },
          "feedbackBudget": { "requestsPerPlayer": 20, "requestsPerGame": 30 }
        }
        """
            .formatted(
                chromeLessonIds.size(),
                lessonIds.stream().map(id -> '"' + id + '"').collect(Collectors.joining(","))));
    write("words.json", entries.toString());
    write(
        "grammar.json",
        """
        {
          "structures": [
            {
              "name": "Present of be",
              "cefr": "Pre-A1",
              "admittingLessonId": "lesson-of-word-off-the-list",
              "frameWords": [],
              "inflections": []
            }
          ],
          "irregularVerbs": []
        }
        """);
    write(
        "ngsl-1.2.csv",
        "Lemma,SFI Rank,SFI,Adjusted Frequency per Million (U)\n" + String.join("\n", rows));
    write("ngsl-1.2-lemmatized-for-teaching.csv", "");
    write(
        "texts.json",
        """
        [
          {
            "id": "text-1",
            "fromLessonId": "lesson-of-word-off-the-list",
            "title": "Home",
            "sentences": ["It is here."]
          }
        ]
        """);
    try {
      return folder.read();
    } catch (IOException unreadable) {
      throw new UncheckedIOException(unreadable);
    }
  }

  private String lessonOf(String wordId) {
    String lessonId = "lesson-of-" + wordId;
    write(
        lessonId + ".json",
        """
        {"id": "%s", "theme": "At home", "wordIds": ["%s"]}
        """
            .formatted(lessonId, wordId));
    return lessonId;
  }

  private void write(String name, String text) {
    try {
      folder.write(name, text);
    } catch (IOException unwritable) {
      throw new UncheckedIOException(unwritable);
    }
  }
}
