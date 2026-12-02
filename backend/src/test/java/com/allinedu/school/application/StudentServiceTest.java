package com.allinedu.school.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.school.domain.model.Section;
import com.allinedu.school.domain.model.Student;
import com.allinedu.school.domain.port.out.SectionRepositoryPort;
import com.allinedu.school.domain.port.out.StudentRepositoryPort;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiFunction;
import org.junit.jupiter.api.Test;

class StudentServiceTest {

    private static final long DOCENTE = 7L;
    private static final long SECCION = 1L;
    private static final Section ASIGNADA = new Section(SECCION, "A", "4.º de primaria", "PRI-04");
    private static final Student ANA = new Student(1L, "Ana Torres", "DEMO-001");
    private static final Student BETO = new Student(2L, "Beto Quispe", "DEMO-002");

    @Test
    void una_seccion_asignada_devuelve_sus_estudiantes() {
        StudentService service = new StudentService(
                secciones((id, seccionId) -> id == DOCENTE && seccionId == SECCION
                        ? Optional.of(ASIGNADA) : Optional.empty()),
                seccionId -> List.of(ANA, BETO));

        assertThat(service.studentsOfSection(DOCENTE, SECCION)).containsExactly(ANA, BETO);
    }

    @Test
    void una_seccion_ajena_lanza_404_y_no_consulta_los_estudiantes() {
        AtomicBoolean consultados = new AtomicBoolean(false);
        StudentService service = new StudentService(
                secciones((id, seccionId) -> Optional.empty()),
                seccionId -> {
                    consultados.set(true);
                    return List.of(ANA);
                });

        assertThatThrownBy(() -> service.studentsOfSection(DOCENTE, 99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Sección no encontrada o no asignada");
        assertThat(consultados).isFalse();
    }

    private static SectionRepositoryPort secciones(
            BiFunction<Long, Long, Optional<Section>> asignada) {
        return new SectionRepositoryPort() {
            @Override
            public List<Section> findByTeacherId(Long teacherId) {
                return List.of();
            }

            @Override
            public Optional<Section> findAssignedToTeacher(Long teacherId, Long sectionId) {
                return asignada.apply(teacherId, sectionId);
            }
        };
    }
}
