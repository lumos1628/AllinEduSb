package com.allinedu.planning.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.allinedu.TestcontainersConfig;
import com.allinedu.planning.PlanningTestData;
import com.allinedu.planning.domain.model.UnitDetail;
import com.allinedu.planning.domain.model.UnitDocument;
import com.allinedu.school.SchoolTestData;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({TestcontainersConfig.class, UnitJdbcAdapter.class, CurriculumCatalog.class})
class UnitJdbcAdapterTest {

    @Autowired
    UnitJdbcAdapter adapter;

    @Autowired
    JdbcTemplate jdbc;

    SchoolTestData school;
    PlanningTestData datos;
    long docente;
    long seccion;
    long planificacion;
    long unidad;

    @BeforeEach
    void setUp() {
        school = new SchoolTestData(jdbc);
        datos = new PlanningTestData(jdbc, school);
        docente = datos.cuenta("Rosa", "Quispe", "planning.adapter@test.allinedu");
        seccion = datos.seccion("A", "PRI-04");
        planificacion = datos.planificacion(seccion, docente, "Plan 2026");
        unidad = datos.unidad(planificacion, "Unidad de prueba", "Situación", "Propósito",
                "¿Pregunta orientadora?", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 15));
        datos.destino(planificacion, seccion);
    }

    @Test
    void ordena_las_sesiones_y_excluye_las_archivadas() {
        datos.competencia(unidad, "MAT_CANTIDAD", "Resolver problemas", "Calcula el vuelto");
        datos.competencia(unidad, "COM_ESCRIBE", null, null);
        long sesion2 = datos.sesion(unidad, 2, "S2", "P2", "BORRADOR", List.of("MAT_CANTIDAD"));
        long sesion1 = datos.sesion(unidad, 1, "S1", "P1", "PUBLICADA", List.of("MAT_CANTIDAD"));
        long sesion3 = datos.sesion(unidad, 3, "S3", "P3", "ARCHIVADA", List.of("MAT_CANTIDAD"));
        datos.actividad(sesion1, 1, "Actividad 1");
        datos.actividad(sesion1, 2, "Actividad 2");
        datos.actividad(sesion2, 1, "Actividad 3");
        datos.archivar(sesion3);

        UnitDetail detalle = adapter.findUnit(unidad).orElseThrow();
        var cantidad = detalle.competencies().stream()
                .filter(c -> c.name().contains("cantidad")).findFirst().orElseThrow();
        var textos = detalle.competencies().stream()
                .filter(c -> c.name().contains("textos")).findFirst().orElseThrow();

        assertThat(detalle.sessions()).extracting(UnitDetail.SessionSummary::number).containsExactly(1, 2);
        assertThat(detalle.sessions()).extracting(UnitDetail.SessionSummary::title).containsExactly("S1", "S2");
        assertThat(detalle.sessions().get(0).activities()).isEqualTo(2);
        assertThat(detalle.sessions().get(1).activities()).isEqualTo(1);
        assertThat(detalle.sessions().get(0).approved()).isTrue();
        assertThat(detalle.sessions().get(1).approved()).isFalse();
        assertThat(detalle.sessionsWorking(cantidad)).isEqualTo(2);
        assertThat(detalle.sessionsWorking(textos)).isZero();
        assertThat(adapter.findUnitSectionIds(unidad)).containsExactly(seccion);
    }

    @Test
    void el_documento_trae_datos_informativos_y_areas_en_orden() {
        datos.ugel(seccion, "UGEL Test");
        datos.asignacion(docente, seccion);
        datos.competencia(unidad, "MAT_CANTIDAD", "Dar vuelto", "Calcula el vuelto");
        datos.competencia(unidad, "COM_ESCRIBE", null, "Escribe un texto");
        datos.enfoque(unidad, "EA", "Respeto a toda forma de vida\nSolidaridad",
                "Reutilizan materiales\nCuidan el agua");
        long criterio = datos.criterio(unidad, "MAT_CANTIDAD", "Suma precios en soles", 1);
        long instrumento = datos.instrumento(unidad, "Escala valorativa", "LISTA_COTEJO");
        datos.criterioInstrumento(instrumento, criterio, "Escala de criterios", 1);

        UnitDocument documento = adapter.findUnitDocument(unidad).orElseThrow();

        assertThat(documento.info().ugel()).isEqualTo("UGEL Test");
        assertThat(documento.info().institution()).isEqualTo("IE de prueba");
        assertThat(documento.info().level()).isEqualTo("Primaria");
        assertThat(documento.info().grade()).isEqualTo("4.º de primaria");
        assertThat(documento.info().sections()).containsExactly("A");
        assertThat(documento.info().teachers()).containsExactly("Rosa Quispe");
        assertThat(documento.situation()).isEqualTo("Situación");
        assertThat(documento.guidingQuestion()).isEqualTo("¿Pregunta orientadora?");
        assertThat(documento.purpose()).isEqualTo("Propósito");
        assertThat(documento.approaches()).extracting(UnitDocument.Approach::name)
                .containsExactly("Enfoque ambiental");
        assertThat(documento.approaches().get(0).values())
                .containsExactly("Respeto a toda forma de vida", "Solidaridad");
        assertThat(documento.areas()).extracting(UnitDocument.Area::name)
                .containsExactly("Matemática", "Comunicación");

        var mat = documento.areas().get(0).competencies().get(0);
        assertThat(mat.name()).isEqualTo("Resuelve problemas de cantidad");
        assertThat(mat.purpose()).isEqualTo("Dar vuelto");
        assertThat(mat.standard()).isNotBlank();
        assertThat(mat.capacities()).isNotEmpty();
        assertThat(mat.performances()).isNotEmpty();
        assertThat(mat.criteria()).containsExactly("Suma precios en soles");
        assertThat(mat.evidence()).isEqualTo("Calcula el vuelto");
        assertThat(mat.instruments()).extracting(UnitDocument.Instrument::type)
                .containsExactly("LISTA_COTEJO");
        assertThat(documento.areas().get(1).competencies().get(0).criteria()).isEmpty();
    }
}
