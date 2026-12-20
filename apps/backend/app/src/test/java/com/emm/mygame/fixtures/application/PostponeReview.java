package com.emm.mygame.fixtures.application;

import java.util.function.Supplier;
import org.springframework.stereotype.Service;

@Service
public class PostponeReview {

  private final String grade = "again";

  public String execute(String command) {
    Supplier<String> anonymous =
        new Supplier<>() {
          @Override
          public String get() {
            return grade;
          }
        };
    return anonymous.get() + new Inner().grade() + new Postponed(command).normalized();
  }

  private static String normalize(String word) {
    return word.strip();
  }

  private class Inner {

    private String grade() {
      return grade;
    }
  }

  private record Postponed(String word) {

    private String normalized() {
      return normalize(word);
    }
  }
}
