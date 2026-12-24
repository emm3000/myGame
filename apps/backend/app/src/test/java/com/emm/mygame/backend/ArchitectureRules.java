package com.emm.mygame.backend;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.type;
import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.annotatedWith;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.name;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.nameMatching;
import static com.tngtech.archunit.core.domain.properties.HasOwner.Predicates.With.owner;
import static com.tngtech.archunit.core.domain.properties.HasParameterTypes.Predicates.rawParameterTypes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaCall;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.domain.PackageMatcher;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

final class ArchitectureRules {

  private static final List<String> FEATURE_ORDER =
      List.of("platform", "content", "account", "learning", "placement");

  private static final List<String> LAYERS = List.of("domain", "application", "infrastructure");

  private static final PackageMatcher FIRST_PACKAGE_UNDER_THE_ROOT =
      PackageMatcher.of("com.emm.mygame.*.(*)..");

  private static final DescribedPredicate<JavaClass> BELONG_TO_A_FEATURE =
      describe("belong to a feature", type -> featureOf(type).isPresent());

  private static final DescribedPredicate<JavaClass> USE_CASES =
      resideInAPackage(BackendPackage.APPLICATION.pattern())
          .and(annotatedWith(Service.class))
          .as("are use cases");

  private static final DescribedPredicate<JavaClass> SPRING_TYPES_BUT_SERVICE_AND_TRANSACTIONAL =
      resideInAPackage("org.springframework..")
          .and(not(type(Service.class)))
          .and(not(type(Transactional.class)))
          .and(not(type(Propagation.class)))
          .and(not(type(Isolation.class)))
          .as("are Spring types other than @Service and @Transactional with its attributes");

  private static final DescribedPredicate<JavaCall<?>> SYSTEM_CLOCK_READS =
      target(
              owner(
                  belongToAnyOf(
                      Instant.class,
                      LocalDate.class,
                      LocalDateTime.class,
                      LocalTime.class,
                      ZonedDateTime.class,
                      OffsetDateTime.class)))
          .and(target(name("now")))
          .and(not(target(rawParameterTypes(Clock.class))))
          .or(
              target(owner(belongToAnyOf(System.class)))
                  .and(target(nameMatching("currentTimeMillis|nanoTime"))))
          .or(target(owner(belongToAnyOf(Clock.class))).and(target(nameMatching("system.*"))))
          .as("the target reads the system clock");

  private static final ArchCondition<JavaClass> HAVE_ONE_PUBLIC_EXECUTE =
      new ArchCondition<>("have one public method, execute, with one parameter") {
        @Override
        public void check(JavaClass useCase, ConditionEvents events) {
          List<JavaMethod> publicMethods =
              useCase.getMethods().stream()
                  .filter(method -> method.getModifiers().contains(JavaModifier.PUBLIC))
                  .toList();
          boolean hasOnePublicExecute =
              publicMethods.size() == 1
                  && publicMethods.getFirst().getName().equals("execute")
                  && publicMethods.getFirst().getRawParameterTypes().size() == 1;
          List<String> names = publicMethods.stream().map(JavaMethod::getName).sorted().toList();
          String message = useCase.getName() + " has the public methods " + names;
          events.add(new SimpleConditionEvent(useCase, hasOnePublicExecute, message));
        }
      };

  private static final ArchCondition<JavaClass> REACH_ANOTHER_USE_CASE =
      new ArchCondition<>("depend on another use case or on a class nested in one") {
        @Override
        public void check(JavaClass origin, ConditionEvents events) {
          Optional<JavaClass> ownUseCase = useCaseAround(origin);
          for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
            Optional<JavaClass> targetUseCase = useCaseAround(dependency.getTargetClass());
            boolean reachesAnother = targetUseCase.isPresent() && !targetUseCase.equals(ownUseCase);
            events.add(
                new SimpleConditionEvent(origin, reachesAnother, dependency.getDescription()));
          }
        }
      };

  private static final ArchCondition<JavaClass> KEEP_THE_FEATURE_ORDER =
      new ArchCondition<>("read an application package only in the order " + FEATURE_ORDER) {
        @Override
        public void check(JavaClass origin, ConditionEvents events) {
          int ownPosition = positionOf(origin);
          String message = origin.getName() + " belongs to a feature the order does not name";
          events.add(new SimpleConditionEvent(origin, ownPosition >= 0, message));
          for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
            JavaClass read = dependency.getTargetClass();
            boolean readsToItsRight =
                resideInAPackage(BackendPackage.APPLICATION.pattern()).test(read)
                    && positionOf(read) > ownPosition;
            events.add(
                new SimpleConditionEvent(origin, !readsToItsRight, dependency.getDescription()));
          }
        }
      };

  static final ArchRule DOMAIN_IS_PLAIN_JAVA =
      classes()
          .that()
          .resideInAPackage(BackendPackage.DOMAIN.pattern())
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage("java..", BackendPackage.DOMAIN.pattern())
          .allowEmptyShould(true);

  static final ArchRule APPLICATION_TAKES_ONLY_SERVICE_AND_TRANSACTIONAL_FROM_SPRING =
      noClasses()
          .that()
          .resideInAPackage(BackendPackage.APPLICATION.pattern())
          .should()
          .dependOnClassesThat(SPRING_TYPES_BUT_SERVICE_AND_TRANSACTIONAL)
          .allowEmptyShould(true);

  static final ArchRule A_USE_CASE_HAS_ONE_PUBLIC_EXECUTE =
      classes().that(USE_CASES).should(HAVE_ONE_PUBLIC_EXECUTE).allowEmptyShould(true);

  static final ArchRule A_USE_CASE_HAS_NO_FINAL_METHOD =
      noMethods()
          .that()
          .areDeclaredInClassesThat(USE_CASES)
          .should()
          .haveModifier(JavaModifier.FINAL)
          .allowEmptyShould(true);

  static final ArchRule A_USE_CASE_IS_NEVER_FINAL =
      classes().that(USE_CASES).should().notHaveModifier(JavaModifier.FINAL).allowEmptyShould(true);

  static final ArchRule A_USE_CASE_CALLS_NO_OTHER_USE_CASE =
      noClasses()
          .that()
          .resideInAPackage(BackendPackage.APPLICATION.pattern())
          .should(REACH_ANOTHER_USE_CASE)
          .allowEmptyShould(true);

  static final ArchRule NO_PACKAGE_IS_NAMED_PORT =
      noClasses().should().resideInAPackage("..port..");

  static final ArchRule CORE_NEVER_READS_THE_SYSTEM_CLOCK =
      noClasses()
          .that()
          .resideInAnyPackage(BackendPackage.DOMAIN.pattern(), BackendPackage.APPLICATION.pattern())
          .should()
          .callMethodWhere(SYSTEM_CLOCK_READS)
          .allowEmptyShould(true);

  static final ArchRule NOTHING_IS_SCHEDULED =
      noClasses()
          .should()
          .dependOnClassesThat(belongToAnyOf(Scheduled.class, EnableScheduling.class));

  static final ArchRule APPLICATION_IS_READ_IN_FEATURE_ORDER =
      classes().that(BELONG_TO_A_FEATURE).should(KEEP_THE_FEATURE_ORDER).allowEmptyShould(true);

  static final ArchRule THE_OVERVIEW_DOMAIN_NEVER_DEPENDS_ON_FRAMES =
      noClasses()
          .that()
          .resideInAPackage(BackendPackage.OVERVIEW_DOMAIN.pattern())
          .should()
          .dependOnClassesThat()
          .resideInAPackage(BackendPackage.FRAMES.pattern())
          .allowEmptyShould(true);

  static final ArchRule EVERY_RULE =
      CompositeArchRule.of(DOMAIN_IS_PLAIN_JAVA)
          .and(APPLICATION_TAKES_ONLY_SERVICE_AND_TRANSACTIONAL_FROM_SPRING)
          .and(A_USE_CASE_HAS_ONE_PUBLIC_EXECUTE)
          .and(A_USE_CASE_IS_NEVER_FINAL)
          .and(A_USE_CASE_HAS_NO_FINAL_METHOD)
          .and(A_USE_CASE_CALLS_NO_OTHER_USE_CASE)
          .and(NO_PACKAGE_IS_NAMED_PORT)
          .and(CORE_NEVER_READS_THE_SYSTEM_CLOCK)
          .and(NOTHING_IS_SCHEDULED)
          .and(APPLICATION_IS_READ_IN_FEATURE_ORDER)
          .and(THE_OVERVIEW_DOMAIN_NEVER_DEPENDS_ON_FRAMES);

  private ArchitectureRules() {}

  static List<String> findPackagesWithoutClasses(JavaClasses backend) {
    return Stream.of(BackendPackage.values())
        .map(BackendPackage::pattern)
        .filter(pattern -> backend.stream().noneMatch(resideInAPackage(pattern)))
        .toList();
  }

  static List<String> findFeaturesWithoutClasses(JavaClasses backend) {
    List<String> featuresWithClasses =
        backend.stream().map(ArchitectureRules::featureOf).flatMap(Optional::stream).toList();
    return FEATURE_ORDER.stream()
        .filter(feature -> !featuresWithClasses.contains(feature))
        .toList();
  }

  private static int positionOf(JavaClass type) {
    return featureOf(type).map(FEATURE_ORDER::indexOf).orElse(-1);
  }

  private static Optional<String> featureOf(JavaClass type) {
    return FIRST_PACKAGE_UNDER_THE_ROOT
        .match(type.getPackageName())
        .map(match -> match.getGroup(1))
        .filter(name -> !LAYERS.contains(name));
  }

  private static Optional<JavaClass> useCaseAround(JavaClass type) {
    return USE_CASES.test(type)
        ? Optional.of(type)
        : type.getEnclosingClass().flatMap(ArchitectureRules::useCaseAround);
  }

  private enum BackendPackage {
    DOMAIN("..domain.."),
    APPLICATION("..application.."),
    OVERVIEW_DOMAIN("..learning.overview.domain.."),
    FRAMES("..learning.frames..");

    private final String pattern;

    BackendPackage(String pattern) {
      this.pattern = pattern;
    }

    private String pattern() {
      return pattern;
    }
  }
}
