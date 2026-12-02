package com.allinedu.planning.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.planning.domain.model.UnitDetail;
import com.allinedu.planning.domain.model.UnitDocument;
import com.allinedu.planning.domain.port.out.TeacherSectionsPort;
import com.allinedu.planning.domain.port.out.UnitRepositoryPort;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class UnitServiceTest {

    private static final long DOCENTE = 7L;
    private static final long UNIDAD = 1L;

    @Test
    void no_muestra_una_unidad_de_otra_seccion() {
        AtomicBoolean consultada = new AtomicBoolean(false);
        UnitService service = service(List.of(2L), unitId -> {
            consultada.set(true);
            return Optional.of(detalle());
        }, unitId -> Optional.empty());

        assertThatThrownBy(() -> service.getUnit(DOCENTE, UNIDAD))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Unidad no encontrada o no asignada");
        assertThat(consultada).isFalse();
    }

    @Test
    void la_unidad_cuenta_cuantas_sesiones_trabajan_cada_competencia() {
        UnitDetail detalle = detalle();
        UnitService service = service(List.of(1L), unitId -> Optional.of(detalle), unitId -> Optional.empty());

        UnitDetail unit = service.getUnit(DOCENTE, UNIDAD);
        var cantidad = unit.competencies().stream()
                .filter(c -> c.name().contains("cantidad")).findFirst().orElseThrow();
        var textos = unit.competencies().stream()
                .filter(c -> c.name().contains("textos")).findFirst().orElseThrow();

        assertThat(unit.sessionsWorking(cantidad)).isEqualTo(2);
        assertThat(unit.sessionsWorking(textos)).isZero();
        assertThat(unit.sessions().get(0).approved()).isTrue();
        assertThat(unit.sessions().get(1).approved()).isFalse();
    }

    @Test
    void no_muestra_el_documento_de_una_unidad_de_otra_seccion() {
        AtomicBoolean consultado = new AtomicBoolean(false);
        UnitService service = service(List.of(2L), unitId -> Optional.empty(), unitId -> {
            consultado.set(true);
            return Optional.of(documento());
        });

        assertThatThrownBy(() -> service.getUnitDocument(DOCENTE, UNIDAD))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Unidad no encontrada o no asignada");
        assertThat(consultado).isFalse();
    }

    @Test
    void el_documento_de_la_unidad_conserva_el_orden_de_areas_y_competencias() {
        UnitDocument documento = documento();
        UnitService service = service(List.of(1L), unitId -> Optional.empty(),
                unitId -> Optional.of(documento));

        UnitDocument doc = service.getUnitDocument(DOCENTE, UNIDAD);

        assertThat(doc.info().ugel()).isEqualTo("UGEL Demo");
        assertThat(doc.guidingQuestion()).isEqualTo("¿Cómo hacemos juguetes?");
        assertThat(doc.areas()).extracting(UnitDocument.Area::name)
                .containsExactly("Matemática", "Comunicación");
        assertThat(doc.areas().get(0).competencies().get(0).criteria())
                .containsExactly("Suma precios en soles");
        assertThat(doc.areas().get(0).competencies().get(0).instruments().get(0).type())
                .isEqualTo("ESCALA_VALORACION");
        assertThat(doc.areas().get(1).competencies().get(0).criteria()).isEmpty();
    }

    @Test
    void una_unidad_sin_secciones_responde_404() {
        UnitService service = service(List.of(), unitId -> Optional.of(detalle()), unitId -> Optional.empty());

        assertThatThrownBy(() -> service.getUnit(DOCENTE, UNIDAD))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Unidad no encontrada o no asignada");
    }

    @Test
    void una_unidad_con_una_seccion_asignada_y_otra_no_es_accesible() {
        UnitService service = service(List.of(1L, 2L), unitId -> Optional.of(detalle()),
                unitId -> Optional.empty());

        assertThat(service.getUnit(DOCENTE, UNIDAD).id()).isEqualTo(UNIDAD);
    }

    private static UnitService service(List<Long> seccionesDeLaUnidad,
                                       Function<Long, Optional<UnitDetail>> unidad,
                                       Function<Long, Optional<UnitDocument>> documento) {
        return service(seccionesDeLaUnidad, unidad, documento, List.of(1L));
    }

    private static UnitService service(List<Long> seccionesDeLaUnidad,
                                       Function<Long, Optional<UnitDetail>> unidad,
                                       Function<Long, Optional<UnitDocument>> documento,
                                       List<Long> seccionesDelDocente) {
        UnitRepositoryPort repository = new UnitRepositoryPort() {
            @Override
            public List<Long> findUnitSectionIds(Long unitId) {
                return seccionesDeLaUnidad;
            }

            @Override
            public Optional<UnitDetail> findUnit(Long unitId) {
                return unidad.apply(unitId);
            }

            @Override
            public Optional<UnitDocument> findUnitDocument(Long unitId) {
                return documento.apply(unitId);
            }
        };
        TeacherSectionsPort teacherSections = teacherId -> seccionesDelDocente;
        return new UnitService(repository, new UnitAccessPolicy(repository, teacherSections));
    }

    private static UnitDetail detalle() {
        return new UnitDetail(1L, "Repartimos", null, null, null, null,
                List.of(new UnitDetail.Competency(20L, "Resuelve problemas de cantidad", null),
                        new UnitDetail.Competency(21L, "Escribe diversos tipos de textos", null)),
                List.of(new UnitDetail.SessionSummary(1L, 1, "S1", null, "PUBLICADA",
                                List.of("Resuelve problemas de cantidad"), 0, 0),
                        new UnitDetail.SessionSummary(2L, 2, "S2", null, "BORRADOR",
                                List.of("Resuelve problemas de cantidad"), 0, 0)));
    }

    private static UnitDocument documento() {
        var cantidad = new UnitDocument.Competency(20L, "Resuelve problemas de cantidad", "Dar vuelto",
                "Estándar IV", List.of("Traduce cantidades"), List.of(), List.of("Suma precios en soles"),
                "Cálculo del vuelto", List.of(new UnitDocument.Instrument("Escala valorativa", "ESCALA_VALORACION")));
        var oral = new UnitDocument.Competency(11L, "Se comunica oralmente", null, null,
                List.of(), List.of(), List.of(), null, List.of());
        return new UnitDocument(1L, "Feria", null, null,
                new UnitDocument.Info("UGEL Demo", "IE Demo", "Primaria", "4.º de primaria", List.of("C"),
                        List.of("Directora"), List.of(), List.of("Docente 4.º C")),
                "Situación", "¿Cómo hacemos juguetes?", null,
                List.of(new UnitDocument.Approach("Enfoque ambiental", List.of("Respeto a toda forma de vida"),
                        List.of("Reutilizan materiales"))),
                List.of(new UnitDocument.Area("Matemática", List.of(cantidad)),
                        new UnitDocument.Area("Comunicación", List.of(oral))));
    }
}
