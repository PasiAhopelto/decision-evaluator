package com.example.decisionevaluator;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.constructors;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.sql.DataSource;

import jakarta.persistence.Entity;

import org.hibernate.annotations.Immutable;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaCall;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.library.GeneralCodingRules;

/**
 * Enforces the code conventions in CLAUDE.md on the main (non-test) code. Bytecode rules use
 * ArchUnit. The logger rule scans the sources instead, because Lombok's {@code @Slf4j} exists only in
 * source: in bytecode its generated logger looks the same as one declared by hand.
 */
class ConventionsTests {

    private static final String BASE_PACKAGE = "com.example.decisionevaluator";
    private static final Path MAIN_SOURCES = Path.of("src/main/java");

    private static final JavaClasses MAIN_CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(BASE_PACKAGE);

    // --- Logging: Lombok @Slf4j only ---

    private static final Pattern HAND_MADE_LOGGING = Pattern.compile(
            "LoggerFactory|getLogger\\s*\\(|import\\s+org\\.slf4j\\.Logger\\s*;"
                    + "|org\\.apache\\.logging|org\\.apache\\.commons\\.logging|java\\.util\\.logging");

    @Test
    void loggersAreCreatedWithLombokSlf4jOnly() throws IOException {
        List<String> violations = new ArrayList<>();
        try (Stream<Path> files = Files.walk(MAIN_SOURCES)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                List<String> lines = Files.readAllLines(file);
                for (int i = 0; i < lines.size(); i++) {
                    if (HAND_MADE_LOGGING.matcher(lines.get(i)).find()) {
                        violations.add(file + ":" + (i + 1) + ": " + lines.get(i).strip());
                    }
                }
            }
        }
        assertThat(violations).as("Use Lombok's @Slf4j instead of declaring loggers by hand").isEmpty();
    }

    @Test
    void noStandardStreamsOrPrintStackTrace() {
        GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS.check(MAIN_CLASSES);
    }

    @Test
    void noJavaUtilLogging() {
        GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING.check(MAIN_CLASSES);
    }

    // --- Database access: JdbcTemplate, not raw JDBC ---

    /**
     * Raw JDBC means managing connections or executing statements yourself. Setting parameters or
     * reading results inside JdbcTemplate callbacks is allowed.
     */
    private static final DescribedPredicate<JavaCall<?>> RAW_JDBC = DescribedPredicate.describe(
            "raw JDBC (Connection, DriverManager, DataSource.getConnection or executing statements)",
            call -> {
                JavaClass owner = call.getTargetOwner();
                String name = call.getTarget().getName();
                return owner.isAssignableTo(Connection.class)
                        || owner.isAssignableTo(DriverManager.class)
                        || (owner.isAssignableTo(DataSource.class) && name.equals("getConnection"))
                        || (owner.isAssignableTo(Statement.class) && (name.startsWith("execute") || name.equals("addBatch")));
            });

    @Test
    void databaseIsAccessedThroughSpringNotRawJdbc() {
        noClasses().should().callCodeUnitWhere(RAW_JDBC)
                .because("CLAUDE.md: use Spring's JdbcTemplate instead of raw JDBC")
                .check(MAIN_CLASSES);
    }

    // --- JPA entities are read-only ---

    @Test
    void entitiesAreImmutable() {
        classes().that().areAnnotatedWith(Entity.class).should().beAnnotatedWith(Immutable.class)
                .check(MAIN_CLASSES);
    }

    @Test
    void entitiesHaveNoSetters() {
        noMethods().that().areDeclaredInClassesThat().areAnnotatedWith(Entity.class)
                .should().haveNameMatching("set[A-Z].*")
                .check(MAIN_CLASSES);
    }

    @Test
    void entitiesHaveOnlyProtectedConstructors() {
        constructors().that().areDeclaredInClassesThat().areAnnotatedWith(Entity.class)
                .should().beProtected()
                .check(MAIN_CLASSES);
    }

    private static final DescribedPredicate<JavaAnnotation<?>> CASCADING_RELATION = DescribedPredicate.describe(
            "a JPA relation with cascade",
            annotation -> annotation.getRawType().getPackageName().equals("jakarta.persistence")
                    && annotation.get("cascade").map(value -> ((Object[]) value).length > 0).orElse(false));

    @Test
    void entityRelationsDoNotCascade() {
        noFields().should().beAnnotatedWith(CASCADING_RELATION).check(MAIN_CLASSES);
    }
}
