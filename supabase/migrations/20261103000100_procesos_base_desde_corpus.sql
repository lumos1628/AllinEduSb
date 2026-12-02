-- Plantillas base de procesos didácticos para las competencias que no tenían.
--
-- Hasta aquí solo MAT_CANTIDAD y COM_LEE tenían secuencia sugerida: en el resto el
-- generador improvisaba el desarrollo. Las secuencias de abajo salen del análisis local
-- de 736 sesiones reales de 4.° grado y multigrado (investigacion/anatomia-sesiones.md),
-- de tres fuentes: una docente de aula, un aula multigrado y un proveedor comercial.
-- Solo entra una secuencia que aparece de forma estable en las tres fuentes.
-- Siguen siendo PRACTICA_IE: no figuran en el CNEB. Cada IE puede reemplazarlas.
-- No se agregan EF, AYC, ER ni COM_ORAL: el corpus no muestra una secuencia estable.

insert into public.procesos_didacticos (institucion_id, area_curricular_id, competencia_id, nombre, origen, nota_fuente)
select null, a.id, c.id, x.nombre, 'PRACTICA_IE', x.nota
from (values
    ('MAT', 'MAT_DATOS', 'Resolución de problemas · secuencia habitual',
     'Sesiones reales de MAT (n=158): familiarización 94-100 %, representación 100 %, formalización 100 %.'),
    ('MAT', 'MAT_FORMA', 'Resolución de problemas · secuencia habitual',
     'Sesiones reales de MAT (n=158): familiarización 94-100 %, representación 100 %, formalización 100 %.'),
    ('MAT', 'MAT_REGULARIDAD', 'Resolución de problemas · secuencia habitual',
     'Sesiones reales de MAT (n=158): familiarización 94-100 %, representación 100 %, formalización 100 %.'),
    ('COM', 'COM_ESCRIBE', 'Producción de textos · secuencia habitual',
     'Sesiones reales de COM (n=176): planificación, textualización y revisión en el 21-53 %, que son las de escritura.'),
    ('CYT', 'CYT_INDAGA', 'Indagación · secuencia habitual',
     'Sesiones reales de CYT (n=107): planteamiento del problema 91-100 %, hipótesis 96-100 %, plan de acción 89-100 %.'),
    ('CYT', 'CYT_EXPLICA', 'Indagación · secuencia habitual',
     'Sesiones reales de CYT (n=107): planteamiento del problema 91-100 %, hipótesis 96-100 %, plan de acción 89-100 %.'),
    ('PS', 'PS_IDENTIDAD', 'Problematización y toma de decisiones · secuencia habitual',
     'Sesiones reales de PS (n=133): problematización 92-100 %, análisis de información 88-100 %, toma de decisiones 92-100 %.'),
    ('PS', 'PS_CONVIVE', 'Problematización y toma de decisiones · secuencia habitual',
     'Sesiones reales de PS (n=133): problematización 92-100 %, análisis de información 88-100 %, toma de decisiones 92-100 %.'),
    ('PS', 'PS_HISTORIA', 'Problematización y toma de decisiones · secuencia habitual',
     'Sesiones reales de PS (n=133): problematización 92-100 %, análisis de información 88-100 %, toma de decisiones 92-100 %.'),
    ('PS', 'PS_AMBIENTE', 'Problematización y toma de decisiones · secuencia habitual',
     'Sesiones reales de PS (n=133): problematización 92-100 %, análisis de información 88-100 %, toma de decisiones 92-100 %.'),
    ('PS', 'PS_ECONOMIA', 'Problematización y toma de decisiones · secuencia habitual',
     'Sesiones reales de PS (n=133): problematización 92-100 %, análisis de información 88-100 %, toma de decisiones 92-100 %.')
) as x(area, competencia, nombre, nota)
join public.areas_curriculares a on a.codigo = x.area
join public.competencias c on c.codigo = x.competencia
     and c.version_curricular_id = (select id from public.versiones_curriculares where codigo = 'CNEB_2016')
where not exists (select 1 from public.procesos_didacticos p
                  where p.institucion_id is null and p.competencia_id = c.id);

insert into public.pasos_proceso_didactico (proceso_id, orden, nombre)
select p.id, x.orden, x.nombre
from public.procesos_didacticos p
join public.competencias c on c.id = p.competencia_id
join (values
    ('MAT', 1, 'Planteamiento del problema'),
    ('MAT', 2, 'Familiarización con el problema'),
    ('MAT', 3, 'Búsqueda y ejecución de la estrategia'),
    ('MAT', 4, 'Socialización de representaciones'),
    ('MAT', 5, 'Formalización y reflexión'),
    ('MAT', 6, 'Planteamiento de otras situaciones'),
    ('COM_ESCRIBE', 1, 'Planificación'),
    ('COM_ESCRIBE', 2, 'Textualización'),
    ('COM_ESCRIBE', 3, 'Revisión'),
    ('CYT', 1, 'Planteamiento del problema'),
    ('CYT', 2, 'Planteamiento de hipótesis'),
    ('CYT', 3, 'Elaboración del plan de acción'),
    ('CYT', 4, 'Recojo de datos y análisis de resultados'),
    ('CYT', 5, 'Estructuración del saber construido'),
    ('CYT', 6, 'Evaluación y comunicación'),
    ('PS', 1, 'Problematización'),
    ('PS', 2, 'Análisis de información'),
    ('PS', 3, 'Toma de decisiones')
) as x(clave, orden, nombre)
  on x.clave = c.codigo
  or (x.clave = split_part(c.codigo, '_', 1) and c.codigo in ('MAT_DATOS', 'MAT_FORMA', 'MAT_REGULARIDAD',
      'CYT_INDAGA', 'CYT_EXPLICA', 'PS_IDENTIDAD', 'PS_CONVIVE', 'PS_HISTORIA', 'PS_AMBIENTE', 'PS_ECONOMIA'))
where p.institucion_id is null
  and c.codigo in ('MAT_DATOS', 'MAT_FORMA', 'MAT_REGULARIDAD', 'COM_ESCRIBE', 'CYT_INDAGA', 'CYT_EXPLICA',
                   'PS_IDENTIDAD', 'PS_CONVIVE', 'PS_HISTORIA', 'PS_AMBIENTE', 'PS_ECONOMIA')
on conflict (proceso_id, orden) do update set nombre = excluded.nombre;
