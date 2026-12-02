package com.allinedu.planning;

import com.allinedu.school.SchoolTestData;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public final class PlanningTestData {

    private final JdbcTemplate jdbc;
    private final SchoolTestData school;

    public PlanningTestData(JdbcTemplate jdbc, SchoolTestData school) {
        this.jdbc = jdbc;
        this.school = school;
    }

    public long cuenta(String nombres, String apellidos, String correo) {
        return school.cuenta(nombres, apellidos, correo);
    }

    public long seccion(String nombre, String gradoCodigo) {
        return school.seccion(nombre, gradoCodigo);
    }

    public void asignacion(long cuentaId, long seccionId) {
        school.asignacion(cuentaId, seccionId);
    }

    public long planificacion(long seccionId, long creadaPor, String nombre) {
        Long institucionId = jdbc.queryForObject(
                "select institucion_id from secciones where id = ?", Long.class, seccionId);
        Long anioId = jdbc.queryForObject(
                "select anio_escolar_id from secciones where id = ?", Long.class, seccionId);
        return jdbc.queryForObject("""
                insert into planificaciones_anuales (institucion_id, anio_escolar_id, nombre, creada_por)
                values (?, ?, ?, ?)
                returning id
                """, Long.class, institucionId, anioId, nombre, creadaPor);
    }

    public long unidad(long planificacionId, String titulo, String situacion, String proposito,
                       String pregunta, LocalDate inicio, LocalDate fin) {
        return unidad(planificacionId, titulo, situacion, proposito, pregunta, inicio, fin, 1);
    }

    public long unidad(long planificacionId, String titulo, String situacion, String proposito,
                       String pregunta, LocalDate inicio, LocalDate fin, int numeroOrden) {
        return jdbc.queryForObject("""
                insert into experiencias_aprendizaje
                    (planificacion_anual_id, tipo, titulo, situacion_significativa, proposito,
                     fecha_inicio, fecha_fin, numero_orden, estado, pregunta_orientadora)
                values (?, 'UNIDAD', ?, ?, ?, ?, ?, ?, 'PUBLICADA', ?)
                returning id
                """, Long.class, planificacionId, titulo, situacion, proposito, inicio, fin, numeroOrden,
                pregunta);
    }

    public void destino(long planificacionId, long seccionId) {
        jdbc.update("""
                insert into destinos_planificacion (planificacion_anual_id, seccion_id)
                values (?, ?)
                """, planificacionId, seccionId);
    }

    public void competencia(long experienciaId, String codigo, String proposito, String evidencia) {
        jdbc.update("""
                insert into experiencias_competencias
                    (experiencia_id, competencia_id, proposito_especifico, evidencia)
                values (?, ?, ?, ?)
                """, experienciaId, competenciaId(codigo), proposito, evidencia);
    }

    public long sesion(long experienciaId, int numero, String titulo, String proposito, String estado,
                       List<String> competencias) {
        Long sesionId = jdbc.queryForObject("""
                insert into sesiones_planificadas (experiencia_id, numero_orden, titulo, proposito, estado)
                values (?, ?, ?, ?, ?)
                returning id
                """, Long.class, experienciaId, numero, titulo, proposito, estado);
        for (String codigo : competencias) {
            jdbc.update("""
                    insert into sesiones_competencias (sesion_id, competencia_id)
                    values (?, ?)
                    """, sesionId, competenciaId(codigo));
        }
        return sesionId;
    }

    public long actividad(long sesionId, int numero, String instrucciones) {
        return actividad(sesionId, numero, null, null, instrucciones, null);
    }

    public long actividad(long sesionId, int numero, String momento, String titulo, String instrucciones,
                          Integer minutos) {
        return jdbc.queryForObject("""
                insert into actividades_sesion
                    (sesion_id, numero_orden, momento, titulo, instrucciones, duracion_minutos)
                values (?, ?, ?, ?, ?, ?)
                returning id
                """, Long.class, sesionId, numero, momento, titulo, instrucciones, minutos);
    }

    public void origenActividad(long actividadId, String origen) {
        jdbc.update("update actividades_sesion set origen = ? where id = ?", origen, actividadId);
    }

    public void archivar(long sesionId) {
        jdbc.update("update sesiones_planificadas set estado = 'ARCHIVADA' where id = ?", sesionId);
    }

    public void enfoque(long experienciaId, String codigo, String valores, String actitudes) {
        Short enfoqueId = jdbc.queryForObject(
                "select id from enfoques_transversales where codigo = ?", Short.class, codigo);
        jdbc.update("""
                insert into experiencias_enfoques (experiencia_id, enfoque_id, valores, actitudes)
                values (?, ?, ?, ?)
                """, experienciaId, enfoqueId, valores, actitudes);
    }

    public long criterio(long experienciaId, String codigo, String descripcion, int orden) {
        return jdbc.queryForObject("""
                insert into criterios_evaluacion (experiencia_id, competencia_id, descripcion, orden)
                values (?, ?, ?, ?)
                returning id
                """, Long.class, experienciaId, competenciaId(codigo), descripcion, orden);
    }

    public long instrumento(long experienciaId, String nombre, String tipo) {
        return jdbc.queryForObject("""
                insert into instrumentos_evaluacion (experiencia_id, nombre, tipo)
                values (?, ?, ?)
                returning id
                """, Long.class, experienciaId, nombre, tipo);
    }

    public long criterioInstrumento(long instrumentoId, long criterioId, String descripcion, int orden) {
        return jdbc.queryForObject("""
                insert into criterios_instrumento (instrumento_id, criterio_id, descripcion, orden)
                values (?, ?, ?, ?)
                returning id
                """, Long.class, instrumentoId, criterioId, descripcion, orden);
    }

    public void nivelInstrumento(long criterioInstrumentoId, String codigo, String descripcion, int orden) {
        jdbc.update("""
                insert into niveles_instrumento (criterio_instrumento_id, codigo, descripcion, orden)
                values (?, ?, ?, ?)
                """, criterioInstrumentoId, codigo, descripcion, orden);
    }

    public void evidencia(long sesionId, String descripcion, String formato) {
        Long unidadId = jdbc.queryForObject(
                "select experiencia_id from sesiones_planificadas where id = ?", Long.class, sesionId);
        jdbc.update("""
                insert into evidencias_previstas (experiencia_id, sesion_id, descripcion, formato)
                values (?, ?, ?, ?)
                """, unidadId, sesionId, descripcion, formato);
    }

    public void dua(long sesionId, String codigo, String descripcion, String origen) {
        Short pautaId = jdbc.queryForObject(
                "select id from pautas_dua where codigo = ?", Short.class, codigo);
        jdbc.update("""
                insert into sesiones_dua (sesion_id, pauta_dua_id, descripcion, origen)
                values (?, ?, ?, ?)
                """, sesionId, pautaId, descripcion, origen);
    }

    public void enfoqueSesion(long sesionId, String codigo, String accionObservable) {
        Short enfoqueId = jdbc.queryForObject(
                "select id from enfoques_transversales where codigo = ?", Short.class, codigo);
        jdbc.update("""
                insert into sesiones_enfoques (sesion_id, enfoque_id, accion_observable)
                values (?, ?, ?)
                """, sesionId, enfoqueId, accionObservable);
    }

    public void materialSesion(long sesionId, String descripcion, Integer cantidad, String caracter, String origen) {
        jdbc.update("""
                insert into sesiones_materiales (sesion_id, descripcion, cantidad, caracter, origen)
                values (?, ?, ?, ?, ?)
                """, sesionId, descripcion, cantidad, caracter, origen);
    }

    public long generacion(long sesionId, long solicitadaPor, String modelo, String salidaJson) {
        return jdbc.queryForObject("""
                insert into generaciones_sesion (sesion_id, solicitada_por, modelo, version_prompt, salida)
                values (?, ?, ?, 'v1', cast(? as jsonb))
                returning id
                """, Long.class, sesionId, solicitadaPor, modelo, salidaJson);
    }

    public void nudo(long sesionId, long generacionId, String tipo, String pregunta, String fragmento,
                     String estado, String respuesta) {
        jdbc.update("""
                insert into nudos_sesion
                    (sesion_id, generacion_id, tipo, pregunta, fragmento, estado, respuesta)
                values (?, ?, ?, ?, ?, ?, ?)
                """, sesionId, generacionId, tipo, pregunta, fragmento, estado, respuesta);
    }

    public void ugel(long seccionId, String ugel) {
        jdbc.update("""
                update instituciones_educativas
                set ugel = ?
                where id = (select institucion_id from secciones where id = ?)
                """, ugel, seccionId);
    }

    private Long competenciaId(String codigo) {
        return jdbc.queryForObject("""
                select c.id from competencias c
                join versiones_curriculares v on v.id = c.version_curricular_id
                where c.codigo = ? and v.codigo = 'CNEB_2016'
                """, Long.class, codigo);
    }
}
