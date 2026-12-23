package br.com.artevidros.materiais;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** HU-06 (T012): o módulo de materiais não conhece orçamentos. FR-006, SC-004, CA-4. */
@AnalyzeClasses(packages = "br.com.artevidros", importOptions = ImportOption.DoNotIncludeTests.class)
class IsolamentoDeOrcamentosTest {

    @ArchTest
    static final ArchRule materiaisNaoDependemDeOrcamentos = noClasses().that()
            .resideInAPackage("..business.materiais..")
            .should().dependOnClassesThat().resideInAnyPackage("..business.orcamentos..", "..business.obras..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule controllerNaoUsaRepositorioDiretamente = noClasses().that()
            .resideInAPackage("..business.materiais..").and().haveSimpleNameEndingWith("Controller")
            .should().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
            .allowEmptyShould(true);
}
