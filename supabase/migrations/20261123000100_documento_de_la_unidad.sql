-- Documento de la unidad (USE_CASES.md UC-27): lo que la unidad dice que se aprende y cómo
-- se evalúa, en el orden del documento que la docente ya conoce: datos informativos,
-- situación significativa, pregunta orientadora, enfoques transversales y, por área, cada
-- competencia con su estándar, capacidades, desempeños, criterios, evidencia e instrumento.
--
-- Casi todo ya existía. Faltaban cuatro datos que el documento real siempre trae:
--   - la UGEL de la institución (datos informativos);
--   - la pregunta orientadora, separada de la situación significativa;
--   - la evidencia de aprendizaje de cada competencia en la unidad;
--   - los enfoques transversales de la unidad, con sus valores y actitudes observables.
--     sesiones_enfoques los tenía por sesión; en la unidad real se deciden una vez para
--     toda la unidad (2 por unidad en las unidades revisadas en investigacion/).

alter table public.instituciones_educativas
    add column if not exists ugel varchar(120);

alter table public.experiencias_aprendizaje
    add column if not exists pregunta_orientadora text;

alter table public.experiencias_competencias
    add column if not exists evidencia text;

create table if not exists public.experiencias_enfoques (
    experiencia_id bigint not null references public.experiencias_aprendizaje(id) on delete cascade,
    enfoque_id smallint not null references public.enfoques_transversales(id),
    valores text not null,
    actitudes text not null,
    primary key (experiencia_id, enfoque_id)
);

alter table public.experiencias_enfoques enable row level security;

comment on column public.instituciones_educativas.ugel is
    'Unidad de Gestión Educativa Local de la que depende la IE. Aparece en los datos informativos de la unidad.';
comment on column public.experiencias_aprendizaje.pregunta_orientadora is
    'La pregunta que plantea la situación significativa y que la unidad busca responder.';
comment on column public.experiencias_competencias.evidencia is
    'Lo que el estudiante produce o hace en la unidad y que muestra el logro de la competencia.';
comment on table public.experiencias_enfoques is
    'Enfoques transversales que la unidad decide trabajar. valores y actitudes: una línea por valor o actitud.';
