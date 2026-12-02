package com.allinedu.school.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.school.domain.model.Section;
import com.allinedu.school.domain.port.out.SectionRepositoryPort;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class SectionServiceTest {

    private static final long DOCENTE = 7L;
    private static final Section SECCION = new Section(1L, "A", "4.º de primaria", "PRI-04");

    @Test
    void mis_secciones_devuelve_las_asignadas_al_docente() {
        SectionService service = new SectionService(repositorio(
                id -> id == DOCENTE ? List.of(SECCION) : List.of(),
                (id, seccionId) -> Optional.empty()));

        assertThat(service.mySections(DOCENTE)).containsExactly(SECCION);
    }

    @Test
    void una_seccion_asignada_se_devuelve() {
        SectionService service = new SectionService(repositorio(
                id -> List.of(),
                (id, seccionId) -> id == DOCENTE && seccionId == 1L
                        ? Optional.of(SECCION) : Optional.empty()));

        assertThat(service.requireAssigned(DOCENTE, 1L)).isEqualTo(SECCION);
    }

    @Test
    void una_seccion_ajena_lanza_el_mismo_404_que_la_web_ya_conoce() {
        SectionService service = new SectionService(repositorio(
                id -> List.of(),
                (id, seccionId) -> Optional.empty()));

        assertThatThrownBy(() -> service.requireAssigned(DOCENTE, 99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Sección no encontrada o no asignada");
    }

    @Test
    void sin_secciones_asignadas_devuelve_lista_vacia() {
        SectionService service = new SectionService(repositorio(
                id -> List.of(),
                (id, seccionId) -> Optional.empty()));

        assertThat(service.mySections(DOCENTE)).isEmpty();
    }

    private static SectionRepositoryPort repositorio(
            Function<Long, List<Section>> porDocente,
            BiFunction<Long, Long, Optional<Section>> asignada) {
        return new SectionRepositoryPort() {
            @Override
            public List<Section> findByTeacherId(Long teacherId) {
                return porDocente.apply(teacherId);
            }

            @Override
            public Optional<Section> findAssignedToTeacher(Long teacherId, Long sectionId) {
                return asignada.apply(teacherId, sectionId);
            }
        };
    }
}
