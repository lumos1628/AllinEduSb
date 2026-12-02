package com.allinedu.planning.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.planning.domain.model.SessionDetail;
import com.allinedu.planning.domain.model.SessionEdit;
import com.allinedu.planning.domain.model.UnitDetail;
import com.allinedu.planning.domain.model.UnitDocument;
import com.allinedu.planning.domain.port.out.SessionRepositoryPort;
import com.allinedu.planning.domain.port.out.TeacherSectionsPort;
import com.allinedu.planning.domain.port.out.UnitRepositoryPort;
import com.allinedu.planning.infrastructure.adapter.in.rest.SessionUpdateRequest;
import com.allinedu.shared.domain.exception.BusinessRuleException;
import com.allinedu.shared.domain.exception.NotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class SessionServiceTest {

    private static final long DOCENTE = 7L;
    private static final long SESION = 3L;
    private static final long UNIDAD = 1L;
    private static final Instant AHORA = Instant.parse("2026-09-14T15:00:00Z");
    private static final Clock RELOJ = Clock.fixed(AHORA, ZoneId.of("America/Lima"));

    private final AtomicReference<SessionEdit> editGuardado = new AtomicReference<>();
    private final AtomicReference<Instant> editadaAt = new AtomicReference<>();
    private final AtomicReference<Instant> aprobadaAt = new AtomicReference<>();
    private final AtomicBoolean aprobada = new AtomicBoolean(false);

    @Test
    void ver_sesion_accesible() {
        SessionService service = service(true, Optional.of(session("BORRADOR")), Optional.of(UNIDAD));

        assertThat(service.getSession(DOCENTE, SESION).title()).isEqualTo("Comparamos fracciones");
    }

    @Test
    void ver_sesion_de_otro_docente_lanza_404() {
        SessionService service = service(false, Optional.of(session("BORRADOR")), Optional.of(UNIDAD));

        assertThatThrownBy(() -> service.getSession(DOCENTE, SESION))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Unidad no encontrada o no asignada");
    }

    @Test
    void sesion_inexistente_lanza_404() {
        SessionService service = service(true, Optional.empty(), Optional.empty());

        assertThatThrownBy(() -> service.getSession(DOCENTE, SESION))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Sesión no encontrada");
    }

    @Test
    void sesion_sin_unidad_lanza_404() {
        SessionDetail sinUnidad = new SessionDetail(SESION, null, null, 0, "S", null, null, "BORRADOR",
                false, null, null, List.of(), List.of(), List.of(), null, List.of(), List.of(), List.of(),
                List.of(), List.of());
        SessionService service = service(true, Optional.of(sinUnidad), Optional.empty());

        assertThatThrownBy(() -> service.getSession(DOCENTE, SESION))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Sesión no encontrada");
    }

    @Test
    void aprobar_un_borrador_lo_marca_como_aprobado() {
        SessionService service = service(true, Optional.of(session("PUBLICADA")), Optional.of(UNIDAD));

        SessionDetail result = service.approveSession(DOCENTE, SESION);

        assertThat(aprobada).isTrue();
        assertThat(aprobadaAt.get()).isEqualTo(AHORA);
        assertThat(result.isDraft()).isFalse();
    }

    @Test
    void no_se_puede_aprobar_la_sesion_de_otro_docente() {
        SessionService service = service(false, Optional.of(session("BORRADOR")), Optional.of(UNIDAD));

        assertThatThrownBy(() -> service.approveSession(DOCENTE, SESION))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Unidad no encontrada o no asignada");
        assertThat(aprobada).isFalse();
    }

    @Test
    void guarda_la_edicion_del_docente_limpiando_los_textos() {
        SessionService service = service(true, Optional.of(session("PUBLICADA")), Optional.of(UNIDAD));
        SessionUpdateRequest request = new SessionUpdateRequest("  Comparamos fracciones  ", " ", 90,
                "Ficha resuelta",
                List.of(new SessionUpdateRequest.Activity(10L, "INICIO", " ", " Saludo y asistencia ", 5)));

        service.updateSession(DOCENTE, SESION, request.toDomain());

        assertThat(editGuardado.get()).isEqualTo(new SessionEdit("Comparamos fracciones", null, 90,
                "Ficha resuelta", List.of(new SessionEdit.ActivityEdit(10L, "INICIO", null,
                        "Saludo y asistencia", 5))));
        assertThat(editadaAt.get()).isEqualTo(AHORA);
    }

    @Test
    void rechaza_una_actividad_fuera_de_los_momentos_de_la_sesion() {
        SessionService service = service(true, Optional.of(session("BORRADOR")), Optional.of(UNIDAD));
        SessionUpdateRequest request = new SessionUpdateRequest("Comparamos fracciones", null, 90, null,
                List.of(new SessionUpdateRequest.Activity(null, "RECREO", null, "Jugar", 10)));

        assertThatThrownBy(() -> service.updateSession(DOCENTE, SESION, request.toDomain()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Cada actividad va en inicio, desarrollo o cierre.");
        assertThat(editGuardado.get()).isNull();
    }

    @Test
    void no_se_puede_editar_la_sesion_de_otro_docente() {
        SessionService service = service(false, Optional.of(session("BORRADOR")), Optional.of(UNIDAD));
        SessionEdit edit = new SessionEdit("Título", null, null, null, List.of());

        assertThatThrownBy(() -> service.updateSession(DOCENTE, SESION, edit))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Unidad no encontrada o no asignada");
        assertThat(editGuardado.get()).isNull();
    }

    @Test
    void una_validacion_fallida_no_guarda_nada() {
        SessionService service = service(true, Optional.of(session("BORRADOR")), Optional.of(UNIDAD));
        SessionEdit edit = new SessionEdit("Título", null, null, null,
                List.of(new SessionEdit.ActivityEdit(null, "RECREO", null, "Jugar", 10)));

        assertThatThrownBy(() -> service.updateSession(DOCENTE, SESION, edit))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Cada actividad va en inicio, desarrollo o cierre.");
        assertThat(editGuardado.get()).isNull();
    }

    private SessionService service(boolean accesible, Optional<SessionDetail> sesion, Optional<Long> unidadId) {
        SessionRepositoryPort repository = new SessionRepositoryPort() {
            @Override
            public Optional<SessionDetail> findSession(Long sessionId) {
                return sesion;
            }

            @Override
            public Optional<Long> findSessionUnitId(Long sessionId) {
                return unidadId;
            }

            @Override
            public void updateSession(Long sessionId, Long unitId, SessionEdit edit, Long teacherId,
                                      Instant editedAt) {
                editGuardado.set(edit);
                editadaAt.set(editedAt);
            }

            @Override
            public void approveSession(Long sessionId, Long teacherId, Instant approvedAt) {
                aprobada.set(true);
                aprobadaAt.set(approvedAt);
            }
        };
        UnitRepositoryPort units = new UnitRepositoryPort() {
            @Override
            public List<Long> findUnitSectionIds(Long unitId) {
                return List.of(UNIDAD);
            }

            @Override
            public Optional<UnitDetail> findUnit(Long unitId) {
                return Optional.empty();
            }

            @Override
            public Optional<UnitDocument> findUnitDocument(Long unitId) {
                return Optional.empty();
            }
        };
        TeacherSectionsPort sections = teacherId -> accesible ? List.of(UNIDAD) : List.of(2L);
        return new SessionService(repository, new UnitAccessPolicy(units, sections), RELOJ);
    }

    private static SessionDetail session(String status) {
        return new SessionDetail(SESION, UNIDAD, "Repartimos en partes iguales", 3, "Comparamos fracciones",
                "Comparar", 90, status, false, null, null,
                List.of("Resuelve problemas de cantidad"), List.of(), List.of(), null, List.of(), List.of(),
                List.of(), List.of(), List.of());
    }
}
