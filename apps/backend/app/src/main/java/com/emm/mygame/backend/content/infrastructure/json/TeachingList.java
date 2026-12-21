package com.emm.mygame.backend.content.infrastructure.json;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

record TeachingList(Map<String, Set<String>> headwordsByForm) {

  private static final String REMARK = "##";

  TeachingList {
    headwordsByForm =
        headwordsByForm.entrySet().stream()
            .collect(
                Collectors.toUnmodifiableMap(
                    Map.Entry::getKey, entry -> Set.copyOf(entry.getValue())));
  }

  static TeachingList parse(String csv) {
    Map<String, Set<String>> headwordsByForm = new HashMap<>();
    for (String line : csv.lines().toList()) {
      if (!line.isEmpty() && !line.startsWith(REMARK)) {
        List<String> forms = List.of(HeadwordList.headwordOf(line).split(",", -1));
        for (String form : forms) {
          headwordsByForm.computeIfAbsent(form, _ -> new HashSet<>()).add(forms.getFirst());
        }
      }
    }
    return new TeachingList(headwordsByForm);
  }

  Set<String> headwordsOf(String form) {
    return headwordsByForm.getOrDefault(form, Set.of());
  }
}
