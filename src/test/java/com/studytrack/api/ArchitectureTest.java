package com.studytrack.api;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * The structure rules of .github/instructions (architecture, coding standards, spring boot) as tests. A feature package
 * holds its own controllers, services, repositories and entities; the layers are told apart by the class name suffix.
 * When a rule fails, fix the code; add an exception only with a reason next to it.
 */
@AnalyzeClasses(packages = "com.studytrack.api", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule controllersDoNotUseRepositories = noClasses().that().haveSimpleNameEndingWith("Controller")
            .should().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
            .because("controllers delegate to a service (architecture.instructions)");

    @ArchTest
    static final ArchRule servicesAndRepositoriesDoNotKnowControllers = noClasses().that()
            .haveSimpleNameEndingWith("Service").or().haveSimpleNameEndingWith("Repository")
            .should().dependOnClassesThat().haveSimpleNameEndingWith("Controller")
            .because("dependencies run controller -> service -> repository, never back");

    @ArchTest
    static final ArchRule repositoriesDoNotUseServices = noClasses().that().haveSimpleNameEndingWith("Repository")
            .should().dependOnClassesThat().haveSimpleNameEndingWith("Service")
            .because("dependencies run controller -> service -> repository, never back");

    @ArchTest
    static final ArchRule transactionsAreNotOnControllersOrRepositories = noClasses().that()
            .haveSimpleNameEndingWith("Controller").or().haveSimpleNameEndingWith("Repository")
            .should().beAnnotatedWith("org.springframework.transaction.annotation.Transactional")
            .because("transaction boundaries belong to service workflows");

    @ArchTest
    static final ArchRule noFieldInjection = noFields().should()
            .beAnnotatedWith("org.springframework.beans.factory.annotation.Autowired")
            .because("dependencies come in through the constructor (coding-standards.instructions)");

    @ArchTest
    static final ArchRule noLombok = noClasses().should().dependOnClassesThat(resideInAPackage("lombok.."))
            .because("this repository does not use Lombok");

    @ArchTest
    static final ArchRule entitiesAreNamedAsEntities = classes().that()
            .areAnnotatedWith("jakarta.persistence.Entity").should().haveSimpleNameEndingWith("Entity")
            .because("the naming rule of project.instructions");

    @ArchTest
    static final ArchRule controllersAreNamedAsControllers = classes().that()
            .areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
            .should().haveSimpleNameEndingWith("Controller");

    @ArchTest
    static final ArchRule nothingOutsideTheFeaturePackagesAndCommonIsAdded = noClasses().should()
            .resideInAnyPackage("..controller..", "..service..", "..dto..", "..model..")
            .because("no application-wide layer packages: each feature owns its layers (architecture.instructions)");

    @ArchTest
    static final ArchRule featurePackagesHaveNoCycles = slices().matching("com.studytrack.api.(*)..")
            .should().beFreeOfCycles();
}
