package com.emm.mygame.backend;

import static org.assertj.core.api.Assertions.assertThat;

import com.puppycrawl.tools.checkstyle.AbstractAutomaticBean.OutputStreamOptions;
import com.puppycrawl.tools.checkstyle.Checker;
import com.puppycrawl.tools.checkstyle.ConfigurationLoader;
import com.puppycrawl.tools.checkstyle.DefaultLogger;
import com.puppycrawl.tools.checkstyle.PropertiesExpander;
import com.puppycrawl.tools.checkstyle.api.CheckstyleException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CheckstyleConfigurationTest {

  private static final String CONFIGURATION = "../config/checkstyle/checkstyle.xml";
  private static final String PRODUCTION = "src/main/java/Sample.java";
  private static final String TEST = "src/test/java/Sample.java";
  private static final String TEST_FIXTURES = "src/testFixtures/java/Sample.java";

  @TempDir Path sources;

  @Test
  void a_plain_line_comment_is_refused() throws Exception {
    String audit = auditOf(PRODUCTION, "class Sample {\n  // counts the reviews\n}\n");

    assertThat(audit).contains("Sample.java:2:", "[comment]");
  }

  @Test
  void a_javadoc_comment_is_refused() throws Exception {
    String audit = auditOf(PRODUCTION, "/** A sample. */\nclass Sample {}\n");

    assertThat(audit).contains("Sample.java:1:", "[comment]");
  }

  @Test
  void a_todo_that_names_no_issue_is_refused() throws Exception {
    String audit = auditOf(PRODUCTION, "class Sample {\n  // TODO split this class\n}\n");

    assertThat(audit).contains("[comment]");
  }

  @Test
  void a_block_comment_that_names_an_issue_is_refused() throws Exception {
    String audit = auditOf(PRODUCTION, "class Sample {\n  /* TODO(#2823) split this class */\n}\n");

    assertThat(audit).contains("Sample.java:2:", "[comment]");
  }

  @Test
  void a_trailing_line_comment_is_refused() throws Exception {
    String audit = auditOf(PRODUCTION, "class Sample {\n  int reviews; // note\n}\n");

    assertThat(audit).contains("Sample.java:2:", "[comment]");
  }

  @Test
  void two_slashes_inside_a_string_or_a_text_block_are_no_comment() throws Exception {
    String audit =
        auditOf(
            PRODUCTION,
            "class Sample {\n"
                + "  String link = \"https://example.com\";\n"
                + "  String block = \"\"\"\n"
                + "      // not a comment\n"
                + "      \"\"\";\n"
                + "}\n");

    assertThat(audit).doesNotContain("[ERROR]");
  }

  @Test
  void a_link_to_the_spec_a_workaround_exists_for_is_admitted() throws Exception {
    String audit =
        auditOf(
            PRODUCTION, "class Sample {\n  // https://bugs.openjdk.org/browse/JDK-8180450\n}\n");

    assertThat(audit).doesNotContain("[ERROR]");
  }

  @Test
  void a_todo_that_names_an_issue_is_admitted() throws Exception {
    String audit = auditOf(PRODUCTION, "class Sample {\n  // TODO(#2823): split this class\n}\n");

    assertThat(audit).doesNotContain("[ERROR]");
  }

  @Test
  void the_reason_on_the_line_above_a_suppress_warnings_is_admitted() throws Exception {
    String audit =
        auditOf(
            PRODUCTION,
            "class Sample {\n"
                + "  // the cast is checked by the sealed switch above\n"
                + "  @SuppressWarnings(\"unchecked\")\n"
                + "  void run() {}\n"
                + "}\n");

    assertThat(audit).doesNotContain("[ERROR]");
  }

  @Test
  void a_production_file_of_251_lines_is_refused() throws Exception {
    assertThat(auditOf(PRODUCTION, classOfLines(250))).doesNotContain("[ERROR]");
    assertThat(auditOf(PRODUCTION, classOfLines(251))).contains("File length is 251 lines");
  }

  @Test
  void a_test_file_of_601_lines_is_refused() throws Exception {
    assertThat(auditOf(TEST, classOfLines(600))).doesNotContain("[ERROR]");
    assertThat(auditOf(TEST, classOfLines(601))).contains("File length is 601 lines");
  }

  @Test
  void a_snake_case_method_name_is_admitted_in_test_sources() throws Exception {
    String audit =
        auditOf(TEST, "class Sample {\n  void refuses_a_review_before_it_is_due() {}\n}\n");

    assertThat(audit).doesNotContain("[ERROR]");
  }

  @Test
  void a_snake_case_method_name_is_admitted_in_test_fixtures() throws Exception {
    String audit =
        auditOf(
            TEST_FIXTURES, "class Sample {\n  void refuses_a_review_before_it_is_due() {}\n}\n");

    assertThat(audit).doesNotContain("[ERROR]");
  }

  @Test
  void a_test_name_may_name_a_type_between_underscores() throws Exception {
    String audit = auditOf(TEST, "class Sample {\n  void refuses_a_DomainError() {}\n}\n");

    assertThat(audit).doesNotContain("[ERROR]");
  }

  @Test
  void a_snake_case_method_name_is_refused_in_production_sources() throws Exception {
    String audit =
        auditOf(PRODUCTION, "class Sample {\n  void refuses_a_review_before_it_is_due() {}\n}\n");

    assertThat(audit).contains("Name 'refuses_a_review_before_it_is_due' must match pattern");
  }

  private String auditOf(String path, String source) throws IOException, CheckstyleException {
    Path file = sources.resolve(path);
    Files.createDirectories(file.getParent());
    Files.writeString(file, source);
    ByteArrayOutputStream report = new ByteArrayOutputStream();
    Checker checker = new Checker();
    checker.setModuleClassLoader(Checker.class.getClassLoader());
    checker.configure(
        ConfigurationLoader.loadConfiguration(
            CONFIGURATION, new PropertiesExpander(new Properties())));
    checker.addListener(new DefaultLogger(report, OutputStreamOptions.CLOSE));
    checker.process(List.of(file.toFile()));
    checker.destroy();
    return report.toString(StandardCharsets.UTF_8);
  }

  private static String classOfLines(int lines) {
    return "class Sample {\n" + "\n".repeat(lines - 2) + "}\n";
  }
}
