package com.emm.mygame.backend.content.infrastructure.json;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.platform.infrastructure.http.JsonMapperConfiguration;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.springframework.core.io.UrlResource;
import tools.jackson.databind.json.JsonMapper;

public record LessonFolder(Path path) {

  private static final JsonMapper JSON = strictMapper();

  public static LessonFolder ofTheRecord(Path path) throws IOException, URISyntaxException {
    Path record = Path.of(LessonFolder.class.getResource("/record-lessons").toURI());
    try (Stream<Path> files = Files.list(record)) {
      for (Path file : files.toList()) {
        Files.copy(file, path.resolve(file.getFileName()));
      }
    }
    return new LessonFolder(path);
  }

  URI uri() {
    return path.toUri();
  }

  public void write(String name, String text) throws IOException {
    Files.writeString(path.resolve(name), text);
  }

  void delete(String name) throws IOException {
    Files.delete(path.resolve(name));
  }

  public void replace(String name, String found, String replacement) throws IOException {
    String text = Files.readString(path.resolve(name));
    assertThat(text).contains(found);
    write(name, text.replace(found, replacement));
  }

  public LessonFiles read() throws IOException {
    return new LessonFilesReader(new UrlResource(uri()), JSON).read();
  }

  private static JsonMapper strictMapper() {
    JsonMapper.Builder builder = JsonMapper.builder();
    new JsonMapperConfiguration().strictJson().customize(builder);
    return builder.build();
  }
}
