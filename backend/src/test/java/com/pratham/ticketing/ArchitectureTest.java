package com.pratham.ticketing;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * The design rules, checked on every build instead of relying on care:
 * features depend on each other in one direction only, and each layer keeps to its job.
 */
@AnalyzeClasses(packages = "com.pratham.ticketing", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule shared_code_does_not_depend_on_any_feature = noClasses()
            .that().resideInAPackage("..ticketing.common..")
            .should().dependOnClassesThat().resideInAnyPackage("..ticketing.auth..", "..ticketing.event..", "..ticketing.booking..");

    @ArchTest
    static final ArchRule events_know_nothing_about_bookings = noClasses()
            .that().resideInAPackage("..ticketing.event..")
            .should().dependOnClassesThat().resideInAPackage("..ticketing.booking..")
            .because("booking depends on event; the reverse would make a cycle (see EventRepository.countConfirmedBookings)");

    @ArchTest
    static final ArchRule auth_knows_nothing_about_events_or_bookings = noClasses()
            .that().resideInAPackage("..ticketing.auth..")
            .should().dependOnClassesThat().resideInAnyPackage("..ticketing.event..", "..ticketing.booking..");

    @ArchTest
    static final ArchRule controllers_go_through_services_not_repositories = noClasses()
            .that().haveSimpleNameEndingWith("Controller")
            .should().dependOnClassesThat().haveSimpleNameEndingWith("Repository");

    @ArchTest
    static final ArchRule nothing_depends_on_a_controller = noClasses()
            .that().haveSimpleNameNotEndingWith("Controller")
            .should().dependOnClassesThat().haveSimpleNameEndingWith("Controller");

    @ArchTest
    static final ArchRule entities_hold_rules_not_framework_code = classes()
            .that().areAnnotatedWith(Entity.class)
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "jakarta.persistence..", "com.pratham.ticketing..");
}
