package com.allinedu.school.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.allinedu.TestcontainersConfig;
import com.allinedu.school.SchoolTestData;
import com.allinedu.school.domain.model.Section;
import com.allinedu.school.domain.model.Student;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({TestcontainersConfig.class, SectionPersistenceAdapter.class, StudentPersistenceAdapter.class})
class SchoolPersistenceAdapterTest {

    @Autowired
    SectionPersistenceAdapter secciones;

    @Autowired
    StudentPersistenceAdapter estudiantes;

    @Autowired
    JdbcTemplate jdbc;

    SchoolTestData datos;

    @BeforeEach
    void setUp() {
        datos = new SchoolTestData(jdbc);
    }

    @Test
    void trae_solo_las_secciones_con_asignacion_vigente_y_ordenadas_por_id() {
        long docente = datos.cuenta("Rosa", "Quispe", "persistencia.docente@test.allinedu");
        long otro = datos.cuenta("Luis", "Huamán", "persistencia.otro@test.allinedu");
        long seccionB = datos.seccion("B", "PRI-04");
        long seccionA = datos.seccion("A", "PRI-04");
        long seccionC = datos.seccion("C", "PRI-04");
        datos.asignacion(docente, seccionB);
        datos.asignacion(docente, seccionA);
        datos.asignacion(docente, seccionC);
        datos.asignacion(otro, datos.seccion("D", "PRI-04"));
        datos.asignacionCerrada(docente, datos.seccion("E", "PRI-04"));

        List<Section> resultado = secciones.findByTeacherId(docente);

        assertThat(resultado).extracting(Section::id)
                .containsExactly(seccionB, seccionA, seccionC);
        assertThat(resultado).extracting(Section::nombre)
                .containsExactly("B", "A", "C");
        assertThat(resultado.get(0).gradoNombre()).isEqualTo("4.º de primaria");
        assertThat(resultado.get(0).descripcion()).isEqualTo("4.º de primaria - B");
    }

    @Test
    void una_seccion_solo_esta_asignada_al_docente_que_la_tiene() {
        long docente = datos.cuenta("Rosa", "Quispe", "persistencia.asignada@test.allinedu");
        long otro = datos.cuenta("Luis", "Huamán", "persistencia.ajena@test.allinedu");
        long seccion = datos.seccion("A", "PRI-04");
        datos.asignacion(docente, seccion);

        assertThat(secciones.findAssignedToTeacher(docente, seccion)).isPresent();
        assertThat(secciones.findAssignedToTeacher(otro, seccion)).isEmpty();
        assertThat(secciones.findAssignedToTeacher(docente, 9999L)).isEmpty();
    }

    @Test
    void trae_los_estudiantes_vigentes_ordenados_por_apellidos_y_luego_nombres() {
        long seccion = datos.seccion("A", "PRI-04");
        long otraSeccion = datos.seccion("B", "PRI-04");
        datos.estudiante("Ana", "Zapata", "PERSISTENCIA-001", seccion);
        datos.estudiante("Beto", "Quispe", "PERSISTENCIA-002", seccion);
        datos.estudiante("Ana", "Quispe", "PERSISTENCIA-003", seccion);
        datos.estudiante("Carlos", "Torres", "PERSISTENCIA-004", otraSeccion);
        long trasladado = datos.estudiante("Dora", "Aguilar", "PERSISTENCIA-005", seccion);
        datos.cerrarUbicacion(trasladado);

        List<Student> resultado = estudiantes.findBySectionId(seccion);

        assertThat(resultado).extracting(Student::name)
                .containsExactly("Ana Quispe", "Beto Quispe", "Ana Zapata");
        assertThat(resultado).extracting(Student::code)
                .containsExactly("PERSISTENCIA-003", "PERSISTENCIA-002", "PERSISTENCIA-001");
    }
}
