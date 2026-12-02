package com.allinedu;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import jakarta.persistence.Entity;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * EL GUARDIÁN DE LA ARQUITECTURA: monolito modular hexagonal.
 * <pre>
 *   com.allinedu.&lt;modulo&gt;.infrastructure ──► application ──► domain     (dentro de un módulo)
 *   modulo A .infrastructure ──► modulo B .domain.port.in / .domain.model   (entre módulos)
 * </pre>
 * Si ./gradlew test pasa, la arquitectura está intacta.
 */
@AnalyzeClasses(packages = "com.allinedu", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final Pattern MODULO = Pattern.compile("^com\\.allinedu\\.([a-z]+)\\..*");
    private static final String SHARED = "shared";

    // ---------- Dentro de cada módulo: el hexágono del Lab 10 ----------

    @ArchTest
    static final ArchRule el_dominio_es_puro = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("..infrastructure..", "..application..",
                    "jakarta..", "org.springframework..")
            .as("El dominio debe ser puro: sin Spring, sin JPA y sin conocer la aplicación ni la infraestructura")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule la_aplicacion_no_conoce_frameworks = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage("..infrastructure..", "jakarta..", "org.springframework..")
            .as("Los services son Java puro (sin @Service ni @Transactional): solo usan puertos del dominio")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule los_modelos_no_son_entidades_jpa = noClasses()
            .that().resideInAPackage("..domain.model..")
            .should().beAnnotatedWith(Entity.class)
            .as("Las entidades JPA viven en infrastructure.adapter.out.persistence")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule los_services_implementan_un_caso_de_uso = classes()
            .that().resideInAPackage("..application..").and().haveSimpleNameEndingWith("Service")
            .should().implement(com.tngtech.archunit.base.DescribedPredicate.describe(
                    "un puerto de entrada (domain.port.in)",
                    (JavaClass interfaz) -> interfaz.getPackageName().contains(".domain.port.in")))
            .as("Cada service implementa un *UseCase de domain.port.in")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule los_controllers_no_tocan_la_persistencia = noClasses()
            .that().resideInAPackage("..adapter.in..")
            .should().dependOnClassesThat().resideInAnyPackage("..adapter.out..", "..domain.port.out..")
            .as("Los controllers llaman a un caso de uso (port.in), nunca a repositorios ni entidades")
            .allowEmptyShould(true);

    // ---------- Entre módulos ----------

    @ArchTest
    static final ArchRule el_nucleo_de_un_modulo_no_conoce_otros_modulos = classes()
            .that().resideInAnyPackage("..domain..", "..application..")
            .should(soloDependenDe("su propio módulo o shared", (origen, destino) -> false))
            .as("domain y application de un módulo no dependen de otros módulos: lo que necesitan lo piden con un port.out")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule los_modulos_se_hablan_por_su_puerto_de_entrada = classes()
            .that().resideInAPackage("..infrastructure..")
            .should(soloDependenDe("el domain.port.in o domain.model de otro módulo",
                    (origen, destino) -> destino.contains(".domain.port.in") || destino.contains(".domain.model")
                            || esRespuestaRestCompartida(origen, destino)))
            .as("Un módulo usa a otro solo por su domain.port.in (y sus modelos), nunca su application ni su infrastructure")
            .allowEmptyShould(true);

    /** El contrato HTTP de la API es uno solo: un adaptador REST puede devolver el *Response de otro módulo. */
    private static boolean esRespuestaRestCompartida(String origen, String destino) {
        return origen.contains(".adapter.in.rest.")
                && destino.contains(".adapter.in.rest.")
                && destino.substring(destino.lastIndexOf('.') + 1).endsWith("Response");
    }

    @ArchTest
    static final ArchRule los_modulos_no_tienen_ciclos = slices()
            .matching("com.allinedu.(*)..")
            .should().beFreeOfCycles()
            .as("Los módulos no forman ciclos de dependencias")
            .allowEmptyShould(true);

    /** Condición: las dependencias hacia OTRO módulo (distinto de shared) solo se permiten si {@code permitido} lo acepta. */
    private static ArchCondition<JavaClass> soloDependenDe(String descripcion, PermisoEntreModulos permitido) {
        return new ArchCondition<>("depender solo de " + descripcion) {
            @Override
            public void check(JavaClass clase, ConditionEvents events) {
                Optional<String> moduloOrigen = modulo(clase.getName());
                if (moduloOrigen.isEmpty() || moduloOrigen.get().equals(SHARED)) {
                    return;
                }
                for (Dependency dependencia : clase.getDirectDependenciesFromSelf()) {
                    String destino = dependencia.getTargetClass().getName();
                    Optional<String> moduloDestino = modulo(destino);
                    boolean otroModulo = moduloDestino.isPresent()
                            && !moduloDestino.get().equals(SHARED)
                            && !moduloDestino.equals(moduloOrigen);
                    if (otroModulo && !permitido.acepta(clase.getName(), destino)) {
                        events.add(SimpleConditionEvent.violated(dependencia, dependencia.getDescription()));
                    }
                }
            }
        };
    }

    private static Optional<String> modulo(String nombreClase) {
        Matcher m = MODULO.matcher(nombreClase);
        return m.matches() ? Optional.of(m.group(1)) : Optional.empty();
    }

    @FunctionalInterface
    private interface PermisoEntreModulos {
        boolean acepta(String origen, String destino);
    }
}
