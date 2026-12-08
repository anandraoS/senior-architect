package com.senior.pocketbank.architecture;

import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition;

/**
 * The architecture rules of the HEXAGONAL variant (brief 4.3), written once as static factories so that the very same
 * rule object runs against the production classes ({@link ArchitectureTest}) and against the deliberately violating probe
 * classes ({@link ArchitectureViolationProbeTest}). Not a test class itself (the name does not end in Test).
 *
 * <p>Reading guide: the hexagon is {@code domain} plus {@code application} (the core); {@code adapter.in} drives it
 * through the input ports; {@code adapter.out} implements the output ports; {@code bootstrap} is the composition root and
 * the only place that sees everything. ArchUnit checks static class-file dependencies only: reflection, Spring wiring by
 * name and SQL text are invisible to it (known defect 7 of the brief). The ArchUnit API names used here are UNVERIFIED
 * (check C-02).
 */
public final class ArchitectureRules {

    private ArchitectureRules() {
    }

    /** domain depends only on java.. and itself. */
    public static ArchRule domainDependsOnlyOnJava() {
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..domain..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..domain..")
                .as("R1 domain depends only on java.. and the domain itself")
                .because("the domain is the innermost ring: no application class, no adapter, no framework");
    }

    /** application depends only on domain and java.. . */
    public static ArchRule applicationDependsOnlyOnDomainAndJava() {
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..application..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..domain..", "..application..")
                .as("R2 application depends only on domain, itself and java..")
                .because("the application core must not know any adapter or framework; it only declares ports");
    }

    /** No Spring, jakarta or JDBC types in domain and application. */
    public static ArchRule coreHasNoFrameworkJakartaOrSqlImports() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAnyPackage("..domain..", "..application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..", "jakarta..", "java.sql..", "javax.sql..")
                .as("R3 domain and application have no org.springframework, jakarta or java.sql dependency")
                .because("the core is tested with plain JUnit and must not be tied to a framework or to JDBC");
    }

    /** Driving adapters see only the input ports (and the domain exceptions). */
    public static ArchRule inputAdaptersUseOnlyInputPorts() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..adapter.in..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..application.port.out..", "..application.service..", "..adapter.out..", "..bootstrap..")
                .as("R4 adapter.in depends on application.port.in only (never port.out, service, adapter.out, bootstrap)")
                .because("a driving adapter calls the core through an input port and cannot tell which service or "
                        + "persistence is behind it");
    }

    /** Driven adapters depend only on the output ports, the domain and technology libraries. */
    public static ArchRule outputAdaptersDependOnlyOnOutputPortsAndDomain() {
        return ArchRuleDefinition.classes()
                .that().resideInAPackage("..adapter.out..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        "java..", "javax..", "org.springframework..", "..domain..", "..application.port.out..",
                        "..adapter.out..")
                .as("R5 adapter.out depends on application.port.out, domain, java.. and the Spring JDBC libraries only")
                .because("a driven adapter implements an output port; it must not call a service or an input port");
    }

    /** The JDBC adapters do not use the memory adapters. */
    public static ArchRule jdbcAdaptersDoNotUseMemoryAdapters() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..persistence.jdbc..")
                .should().dependOnClassesThat().resideInAPackage("..persistence.memory..")
                .as("R6a persistence.jdbc does not depend on persistence.memory")
                .because("the two persistence technologies are interchangeable by property and must stay independent");
    }

    /** The memory adapters do not use the JDBC adapters. */
    public static ArchRule memoryAdaptersDoNotUseJdbcAdapters() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..persistence.memory..")
                .should().dependOnClassesThat().resideInAPackage("..persistence.jdbc..")
                .as("R6b persistence.memory does not depend on persistence.jdbc")
                .because("the two persistence technologies are interchangeable by property and must stay independent");
    }

    /** The fault adapter is independent of the persistence adapters, the web adapter and the composition root. */
    public static ArchRule faultAdapterIsIndependent() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..adapter.out.fault..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..adapter.out.persistence..", "..adapter.in..", "..bootstrap..")
                .as("R7 adapter.out.fault depends on no persistence adapter, no driving adapter and not on bootstrap")
                .because("adapters of different technologies and directions do not know each other");
    }

    /** The persistence adapters are independent of the fault adapter, the web adapter and the composition root. */
    public static ArchRule persistenceAdaptersDoNotUseOtherAdapters() {
        return ArchRuleDefinition.noClasses()
                .that().resideInAPackage("..adapter.out.persistence..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..adapter.out.fault..", "..adapter.in..", "..bootstrap..")
                .as("R8 adapter.out.persistence depends on no fault adapter, no driving adapter and not on bootstrap")
                .because("adapters of different technologies and directions do not know each other");
    }

    /** Only the composition root (and the application class in the root package) may depend on bootstrap. */
    public static ArchRule onlyBootstrapDependsOnBootstrap() {
        return ArchRuleDefinition.noClasses()
                .that().resideOutsideOfPackages("..bootstrap..", "com.senior.pocketbank")
                .should().dependOnClassesThat().resideInAPackage("..bootstrap..")
                .as("R9 nothing outside bootstrap and the root application depends on bootstrap")
                .because("the composition root knows everybody; nobody may know it");
    }

    /** No dependency cycles between the top-level packages (domain, application, adapter, bootstrap). */
    public static ArchRule noCyclesBetweenTopLevelPackages() {
        return SlicesRuleDefinition.slices()
                .matching("com.senior.pocketbank.(*)..")
                .should().beFreeOfCycles()
                .as("R10 no cycles between domain, application, adapter and bootstrap")
                .because("a cycle would make the hexagon's direction of dependencies meaningless");
    }
}
