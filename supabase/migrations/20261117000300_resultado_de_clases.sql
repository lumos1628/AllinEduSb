-- Resultado de cada clase: la docente valida si lo previsto se logró o no (USE_CASES.md UC-26).
-- Se usa ejecuciones_sesion, que ya existe y de la que cuelga la evidencia por criterio:
--   REALIZADA    → la clase se dictó y se logró lo previsto.
--   REPROGRAMADA → no se logró (o una actividad la ocupó) y la sesión se aplazó a otra clase.
-- Solo faltaba saber a qué bloque del horario pertenece la clase.

alter table public.ejecuciones_sesion
    add column if not exists horario_id bigint references public.horarios_seccion(id);

-- Una clase (bloque + fecha) tiene a lo sumo un resultado.
create unique index if not exists uq_ejecucion_en_bloque_y_fecha
    on public.ejecuciones_sesion (horario_id, fecha)
    where horario_id is not null;

comment on column public.ejecuciones_sesion.horario_id is
    'Bloque del horario de la sección en el que se dictó (o se debió dictar) la clase.';
comment on column public.ejecuciones_sesion.estado is
    'REALIZADA: se logró. REPROGRAMADA: no se logró y la sesión se aplazó. En REPROGRAMADA, '
    'sesion_planificada_id es la sesión aplazada, que ya tiene otra fecha.';
