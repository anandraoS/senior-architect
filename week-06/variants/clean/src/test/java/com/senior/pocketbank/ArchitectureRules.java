package com.senior.pocketbank;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.lang.ArchRule;

/**
 * Test helper (not a test): the architecture rules of the CLEAN variant as static factories (brief 4.2). The same rule
 * object runs against the production classes in {@code ArchitectureTest} and against the deliberately violating probe
 * classes in {@code ArchitectureViolationProbeTest}, which is the proof that each rule can fail.
 *
 * <p>Honest limit (known defect 7): ArchUnit checks static class-file dependencies only. Reflection, wiring by name and SQL
 * text are invisible to it.
 */
public final class ArchitectureRules {

    private static final String ROOT = "com.senior.pocketbank";

    private ArchitectureRules() {
    }

    /** R1: the entity ring depends only on itself and on the JDK. */
    public static ArchRule entityDependsOnlyOnJava() {
        return noClasses().that().resideInAPackage("..entity..")
                .should().dependOnClassesThat().resideOutsideOfPackages(ROOT + ".entity..", "java..")
                .as("R1: entity depends only on java.. and itself")
                .because("the entities are the innermost circle: pure Java, no knowledge of any outer ring");
    }

    /** R2: the use-case ring depends only on the entity ring, itself and the JDK. */
    public static ArchRule usecaseDependsOnlyOnEntityAndJava() {
        return noClasses().that().resideInAPackage("..usecase..")
                .should().dependOnClassesThat().resideOutsideOfPackages(ROOT + ".usecase..", ROOT + ".entity..", "java..")
                .as("R2: usecase depends only on entity, usecase and java..")
                .because("source code dependencies point inward only: a use case may know the entities, never an adapter");
    }

    /** R3: the adapters depend inward (use case, entity) or on libraries, never on the framework ring or the root. */
    public static ArchRule adaptersDependInwardOrOnLibraries() {
        return noClasses().that().resideInAPackage("..adapter..")
                .should().dependOnClassesThat().resideOutsideOfPackages(
                        ROOT + ".adapter..", ROOT + ".usecase..", ROOT + ".entity..",
                        "java..", "javax..", "jakarta..", "org.springframework..", "org.slf4j..", "tools.jackson..",
                        "com.fasterxml.jackson..")
                .as("R3: adapter depends on usecase, entity, java.. and framework libraries only")
                .because("an adapter may use its own library, but it may not reach outward to the composition root");
    }

    /** R4a: the web adapter does not depend on the persistence adapters. */
    public static ArchRule webDoesNotDependOnPersistence() {
        return noClasses().that().resideInAPackage("..adapter.web..")
                .should().dependOnClassesThat().resideInAPackage("..adapter.persistence..")
                .as("R4a: adapter.web does not depend on adapter.persistence")
                .because("adapters talk to the use cases through the boundaries, never to each other");
    }

    /** R4b: the persistence adapters do not depend on the web adapter. */
    public static ArchRule persistenceDoesNotDependOnWeb() {
        return noClasses().that().resideInAPackage("..adapter.persistence..")
                .should().dependOnClassesThat().resideInAPackage("..adapter.web..")
                .as("R4b: adapter.persistence does not depend on adapter.web")
                .because("storage must not know how results are presented");
    }

    /** R4c: the jdbc adapter does not depend on the memory adapter. */
    public static ArchRule jdbcDoesNotDependOnMemory() {
        return noClasses().that().resideInAPackage("..adapter.persistence.jdbc..")
                .should().dependOnClassesThat().resideInAPackage("..adapter.persistence.memory..")
                .as("R4c: adapter.persistence.jdbc does not depend on adapter.persistence.memory")
                .because("the two persistence adapters are interchangeable alternatives behind the same gateways");
    }

    /** R4d: the memory adapter does not depend on the jdbc adapter. */
    public static ArchRule memoryDoesNotDependOnJdbc() {
        return noClasses().that().resideInAPackage("..adapter.persistence.memory..")
                .should().dependOnClassesThat().resideInAPackage("..adapter.persistence.jdbc..")
                .as("R4d: adapter.persistence.memory does not depend on adapter.persistence.jdbc")
                .because("swapping the property must never need a change in the other adapter");
    }

    /** R5: nothing outside the framework ring and the root application class depends on the framework ring. */
    public static ArchRule frameworkIsReferencedOnlyFromFrameworkAndRoot() {
        return noClasses().that().resideOutsideOfPackages("..framework..", ROOT)
                .should().dependOnClassesThat().resideInAPackage("..framework..")
                .as("R5: nothing outside framework and the root application depends on framework")
                .because("the framework ring is the outermost circle and the composition root: it knows everyone, nobody knows it");
    }

    /** R6: the two inner rings contain no Spring, Jakarta or java.sql dependency. */
    public static ArchRule innerRingsHaveNoFrameworkImports() {
        return noClasses().that().resideInAnyPackage("..entity..", "..usecase..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..", "java.sql..", "javax.sql..")
                .as("R6: no org.springframework, jakarta or java.sql in entity and usecase")
                .because("business rules must run, and be tested, without a web stack, a container or a database driver");
    }
}
