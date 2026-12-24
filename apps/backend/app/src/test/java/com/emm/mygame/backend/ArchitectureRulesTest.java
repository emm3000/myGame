package com.emm.mygame.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.fixtures.account.mail.infrastructure.ScaffoldChoiceMailer;
import com.emm.mygame.fixtures.account.mail.infrastructure.ScaffoldLanguageMailer;
import com.emm.mygame.fixtures.account.mail.infrastructure.TextOfTheDayMailer;
import com.emm.mygame.fixtures.application.AnswerOrSkipReview;
import com.emm.mygame.fixtures.application.AnswerReview;
import com.emm.mygame.fixtures.application.AnswerReviewCommand;
import com.emm.mygame.fixtures.application.AnswerReviewPair;
import com.emm.mygame.fixtures.application.AnsweredReview;
import com.emm.mygame.fixtures.application.FinalAnswerReview;
import com.emm.mygame.fixtures.application.FinishCourse;
import com.emm.mygame.fixtures.application.FinishLesson;
import com.emm.mygame.fixtures.application.LessonReviews;
import com.emm.mygame.fixtures.application.PostponeReview;
import com.emm.mygame.fixtures.application.PublishSignUp;
import com.emm.mygame.fixtures.application.RateReview;
import com.emm.mygame.fixtures.application.ResumeLesson;
import com.emm.mygame.fixtures.application.ResumeReview;
import com.emm.mygame.fixtures.application.RunReview;
import com.emm.mygame.fixtures.application.SkipLesson;
import com.emm.mygame.fixtures.content.application.TextOfTheDay;
import com.emm.mygame.fixtures.domain.ClockReader;
import com.emm.mygame.fixtures.domain.SpringAwareCard;
import com.emm.mygame.fixtures.infrastructure.AnswerReviewController;
import com.emm.mygame.fixtures.infrastructure.ReviewSweep;
import com.emm.mygame.fixtures.infrastructure.SchedulingConfiguration;
import com.emm.mygame.fixtures.infrastructure.TwiceDailySweep;
import com.emm.mygame.fixtures.learning.curriculum.infrastructure.PlacementAnswerReader;
import com.emm.mygame.fixtures.learning.frames.domain.AnchorFrame;
import com.emm.mygame.fixtures.learning.overview.domain.FramedLearner;
import com.emm.mygame.fixtures.learning.scaffold.application.ScaffoldChoice;
import com.emm.mygame.fixtures.placement.application.PlacementAnswer;
import com.emm.mygame.fixtures.platform.infrastructure.TextOfTheDayLog;
import com.emm.mygame.fixtures.port.ReviewPort;
import com.emm.mygame.fixtures.report.domain.WeeklyReport;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.assertj.core.api.AbstractThrowableAssert;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

class ArchitectureRulesTest {

  @Test
  void the_backend_keeps_every_rule() {
    JavaClasses backend =
        new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .withImportOption(new ImportOption.DoNotIncludeGradleTestFixtures())
            .importPackages("com.emm.mygame.backend");

    assertThatCode(() -> ArchitectureRules.EVERY_RULE.check(backend)).doesNotThrowAnyException();
  }

  @Test
  void every_package_a_rule_names_holds_a_class_of_the_backend() {
    assertThat(ArchitectureRules.findPackagesWithoutClasses(importBackend())).isEmpty();
  }

  @Test
  void every_feature_of_the_order_holds_a_class_of_the_backend() {
    assertThat(ArchitectureRules.findFeaturesWithoutClasses(importBackend())).isEmpty();
  }

  @Test
  void a_use_case_with_one_public_execute_keeps_every_rule() {
    JavaClasses wellShaped = new ClassFileImporter().importClasses(AnswerReview.class);

    assertThatCode(() -> ArchitectureRules.EVERY_RULE.check(wellShaped)).doesNotThrowAnyException();
  }

  @Test
  void a_use_case_beside_its_command_its_result_and_its_controller_keeps_every_rule() {
    JavaClasses wellShaped =
        new ClassFileImporter()
            .importClasses(
                AnswerReview.class,
                AnswerReviewCommand.class,
                AnsweredReview.class,
                AnswerReviewController.class);

    assertThatCode(() -> ArchitectureRules.EVERY_RULE.check(wellShaped)).doesNotThrowAnyException();
  }

  @Test
  void a_domain_class_that_uses_a_spring_type_is_refused() {
    assertThatRuleRefuses(ArchitectureRules.DOMAIN_IS_PLAIN_JAVA, SpringAwareCard.class);
  }

  @Test
  void an_application_class_may_carry_service_and_transactional_and_no_other_spring_type() {
    assertThatRuleRefuses(
            ArchitectureRules.APPLICATION_TAKES_ONLY_SERVICE_AND_TRANSACTIONAL_FROM_SPRING,
            PublishSignUp.class)
        .hasMessageContaining(ApplicationEventPublisher.class.getName())
        .hasMessageNotContaining(Service.class.getPackageName())
        .hasMessageNotContaining(Transactional.class.getPackageName());
  }

  @Test
  void a_use_case_with_two_public_methods_is_refused() {
    assertThatRuleRefuses(
        ArchitectureRules.A_USE_CASE_HAS_ONE_PUBLIC_EXECUTE, AnswerOrSkipReview.class);
  }

  @Test
  void a_use_case_whose_one_public_method_is_not_execute_is_refused() {
    assertThatRuleRefuses(ArchitectureRules.A_USE_CASE_HAS_ONE_PUBLIC_EXECUTE, RunReview.class);
  }

  @Test
  void a_use_case_whose_execute_takes_two_parameters_is_refused() {
    assertThatRuleRefuses(
        ArchitectureRules.A_USE_CASE_HAS_ONE_PUBLIC_EXECUTE, AnswerReviewPair.class);
  }

  @Test
  void a_use_case_with_a_final_method_is_refused() {
    assertThatRuleRefuses(
        ArchitectureRules.A_USE_CASE_HAS_NO_FINAL_METHOD, FinalAnswerReview.class);
  }

  @Test
  void a_final_use_case_is_refused() {
    assertThatRuleRefuses(ArchitectureRules.A_USE_CASE_IS_NEVER_FINAL, FinalAnswerReview.class);
  }

  @Test
  void a_use_case_that_calls_another_is_refused() {
    assertThatRuleRefuses(
        ArchitectureRules.A_USE_CASE_CALLS_NO_OTHER_USE_CASE,
        FinishLesson.class,
        AnswerReview.class);
  }

  @Test
  void a_use_case_that_reaches_another_through_a_helper_is_refused() {
    assertThatRuleRefuses(
        ArchitectureRules.A_USE_CASE_CALLS_NO_OTHER_USE_CASE,
        LessonReviews.class,
        FinishCourse.class,
        AnswerReview.class);
  }

  @Test
  void a_use_case_whose_nested_classes_refer_to_it_keeps_every_rule() {
    JavaClasses useCaseWithItsNestedClasses =
        new ClassFileImporter()
            .withImportOption(location -> location.contains("/PostponeReview"))
            .importPackagesOf(PostponeReview.class);

    assertThatCode(() -> ArchitectureRules.EVERY_RULE.check(useCaseWithItsNestedClasses))
        .doesNotThrowAnyException();
  }

  @Test
  void a_nested_class_that_reaches_a_use_case_other_than_its_host_is_refused() {
    assertThatRuleRefuses(
        ArchitectureRules.A_USE_CASE_CALLS_NO_OTHER_USE_CASE,
        SkipLesson.Answers.class,
        SkipLesson.class,
        AnswerReview.class);
  }

  @Test
  void a_use_case_that_reaches_another_through_a_nested_class_of_it_is_refused() {
    assertThatRuleRefuses(
        ArchitectureRules.A_USE_CASE_CALLS_NO_OTHER_USE_CASE,
        ResumeLesson.class,
        ResumeReview.class,
        ResumeReview.Resumption.class);
  }

  @Test
  void a_use_case_nested_in_another_that_calls_its_host_is_refused() {
    assertThatRuleRefuses(
        ArchitectureRules.A_USE_CASE_CALLS_NO_OTHER_USE_CASE,
        RateReview.RateLesson.class,
        RateReview.class);
  }

  @Test
  void a_package_named_port_is_refused() {
    assertThatRuleRefuses(ArchitectureRules.NO_PACKAGE_IS_NAMED_PORT, ReviewPort.class);
  }

  @Test
  void a_core_class_that_calls_instant_now_is_refused() {
    assertThatRuleRefuses(ArchitectureRules.CORE_NEVER_READS_THE_SYSTEM_CLOCK, ClockReader.class)
        .hasMessageContaining("Instant.now()");
  }

  @Test
  void a_core_class_that_reads_the_system_clock_any_other_way_is_refused() {
    assertThatRuleRefuses(ArchitectureRules.CORE_NEVER_READS_THE_SYSTEM_CLOCK, ClockReader.class)
        .message()
        .contains(
            "LocalDate.now(java.time.ZoneId)",
            "LocalDateTime.now(java.time.ZoneId)",
            "LocalTime.now()",
            "ZonedDateTime.now()",
            "OffsetDateTime.now()",
            "System.currentTimeMillis()",
            "System.nanoTime()",
            "Clock.systemUTC()",
            "Clock.systemDefaultZone()",
            "Clock.system(java.time.ZoneId)");
  }

  @Test
  void a_method_marked_scheduled_is_refused() {
    assertThatRuleRefuses(ArchitectureRules.NOTHING_IS_SCHEDULED, ReviewSweep.class);
  }

  @Test
  void a_method_marked_scheduled_twice_is_refused() {
    assertThatRuleRefuses(ArchitectureRules.NOTHING_IS_SCHEDULED, TwiceDailySweep.class);
  }

  @Test
  void a_class_that_enables_scheduling_is_refused() {
    assertThatRuleRefuses(ArchitectureRules.NOTHING_IS_SCHEDULED, SchedulingConfiguration.class);
  }

  @Test
  void a_class_that_reads_the_application_of_a_feature_to_its_right_is_refused() {
    assertThatRuleRefuses(
            ArchitectureRules.APPLICATION_IS_READ_IN_FEATURE_ORDER, ScaffoldChoiceMailer.class)
        .hasMessageContaining(ScaffoldChoice.class.getName());
  }

  @Test
  void a_platform_class_that_reads_the_application_of_content_is_refused() {
    assertThatRuleRefuses(
            ArchitectureRules.APPLICATION_IS_READ_IN_FEATURE_ORDER, TextOfTheDayLog.class)
        .hasMessageContaining(TextOfTheDay.class.getName());
  }

  @Test
  void a_learning_class_that_reads_the_application_of_placement_is_refused() {
    assertThatRuleRefuses(
            ArchitectureRules.APPLICATION_IS_READ_IN_FEATURE_ORDER, PlacementAnswerReader.class)
        .hasMessageContaining(PlacementAnswer.class.getName());
  }

  @Test
  void a_class_that_reads_the_application_of_a_feature_to_its_left_keeps_every_rule() {
    JavaClasses readerToItsLeft = new ClassFileImporter().importClasses(TextOfTheDayMailer.class);

    assertThatCode(() -> ArchitectureRules.EVERY_RULE.check(readerToItsLeft))
        .doesNotThrowAnyException();
  }

  @Test
  void a_class_that_reads_the_domain_of_a_feature_to_its_right_keeps_every_rule() {
    JavaClasses domainReader = new ClassFileImporter().importClasses(ScaffoldLanguageMailer.class);

    assertThatCode(() -> ArchitectureRules.EVERY_RULE.check(domainReader))
        .doesNotThrowAnyException();
  }

  @Test
  void a_class_of_a_feature_the_order_does_not_name_is_refused() {
    assertThatRuleRefuses(
        ArchitectureRules.APPLICATION_IS_READ_IN_FEATURE_ORDER, WeeklyReport.class);
  }

  @Test
  void a_class_of_the_overview_domain_that_depends_on_frames_is_refused() {
    assertThatRuleRefuses(
            ArchitectureRules.THE_OVERVIEW_DOMAIN_NEVER_DEPENDS_ON_FRAMES, FramedLearner.class)
        .hasMessageContaining(AnchorFrame.class.getName());
  }

  private static JavaClasses importBackend() {
    return new ClassFileImporter()
        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
        .withImportOption(new ImportOption.DoNotIncludeGradleTestFixtures())
        .importPackages("com.emm.mygame.backend");
  }

  private static AbstractThrowableAssert<?, ? extends Throwable> assertThatRuleRefuses(
      ArchRule rule, Class<?>... fixtures) {
    JavaClasses imported = new ClassFileImporter().importClasses(fixtures);
    return assertThatThrownBy(() -> rule.check(imported))
        .isInstanceOf(AssertionError.class)
        .hasMessageContaining(fixtures[0].getName());
  }
}
