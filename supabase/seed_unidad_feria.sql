-- ============================================================================
-- Segunda unidad del IV bimestre de 4.o B: «Hacemos juguetes para la feria del aula».
-- Va del 09-nov al 04-dic (4 semanas) y sigue a «Repartimos de forma justa en la olla común del barrio»,
-- que terminó el 07-nov. Sin ella, el escritorio se queda sin unidad y ninguna
-- clase se puede preparar.
--
-- Datos sintéticos de demostración. La creación de unidades en la app y su
-- elaboración colegiada todavía no existen: por ahora la unidad entra por semilla.
--
-- Se puede correr varias veces y sobre una base ya usada: no duplica nada ni pisa
-- lo que la docente cambió después en la app (todo es DO NOTHING / NOT EXISTS).
-- Las sesiones de la primera semana quedan en su clase del horario; si ese bloque
-- ya tiene una sesión, la nueva queda sin fecha.
-- ============================================================================

BEGIN;

CREATE TEMP TABLE ctx7 AS
WITH sec AS (
    SELECT s.id, s.anio_escolar_id
      FROM public.secciones s
      JOIN public.grados_educativos g ON g.id = s.grado_id
     WHERE g.numero = 4 AND s.nombre = 'B' AND s.activa
       AND g.nivel_id = (SELECT id FROM public.niveles_educativos WHERE codigo='PRIMARIA')
     ORDER BY s.id LIMIT 1
)
SELECT ae.institucion_id,
       (SELECT id FROM public.periodos_evaluacion
         WHERE anio_escolar_id = ae.id AND tipo='BIMESTRE' AND numero=4) AS bimestre_iv,
       (SELECT ad.cuenta_usuario_id FROM public.asignaciones_docentes ad
         WHERE ad.seccion_id = (SELECT id FROM sec)
           AND ad.es_tutor AND ad.vigente_hasta IS NULL
         ORDER BY ad.id LIMIT 1) AS tutora_id,
       (SELECT id FROM sec) AS seccion_id,
       (SELECT pa.id FROM public.planificaciones_anuales pa
          JOIN public.destinos_planificacion dp ON dp.planificacion_anual_id = pa.id
         WHERE pa.anio_escolar_id = ae.id AND dp.seccion_id = (SELECT id FROM sec)
         ORDER BY pa.id LIMIT 1) AS planificacion_id
FROM public.anios_escolares ae WHERE ae.anio = 2026 ORDER BY ae.id LIMIT 1;

-- 1. La unidad
INSERT INTO public.experiencias_aprendizaje
    (planificacion_anual_id, tipo, titulo, situacion_significativa, proposito,
     fecha_inicio, fecha_fin, numero_orden, estado)
SELECT c.planificacion_id, 'UNIDAD', 'Hacemos juguetes para la feria del aula',
       'Se acerca fin de año y en el barrio se juntan botellas, chapas y cartones. El aula quiere hacer una feria de juguetes con ese material para reunir fondos para la chocolatada de diciembre. ¿Cómo hacemos juguetes que duren, cuánto cobramos y cómo invitamos a las familias?',
       'Resolver problemas de compra y venta con dinero, leer y escribir textos para la feria, y probar qué material sirve para cada juguete.',
       DATE '2026-11-09', DATE '2026-12-04', 7, 'EN_CURSO'
FROM ctx7 c WHERE c.planificacion_id IS NOT NULL
ON CONFLICT (planificacion_anual_id, numero_orden) DO NOTHING;

CREATE TEMP TABLE uni7 AS
SELECT e.id AS experiencia_id FROM public.experiencias_aprendizaje e, ctx7 c
WHERE e.planificacion_anual_id = c.planificacion_id AND e.numero_orden = 7;

INSERT INTO public.experiencias_competencias (experiencia_id, competencia_id, proposito_especifico)
SELECT u.experiencia_id, c.id, x.prop
FROM uni7 u
JOIN (VALUES
    ('MAT_CANTIDAD', 'Sumar y restar precios en soles para saber cuánto cuesta un juguete y cuánto vuelto dar.'),
    ('COM_LEE',      'Leer textos instructivos para armar juguetes y afiches de otras ferias.'),
    ('COM_ESCRIBE',  'Planificar, escribir y revisar el afiche que invita a las familias.'),
    ('CYT_INDAGA',   'Probar qué material reciclado resiste más y sirve para cada juguete.'),
    ('PS_ECONOMIA',  'Distinguir lo que se necesita de lo que se quiere y armar un presupuesto.')
) AS x(cod, prop) ON TRUE
JOIN public.competencias c ON c.codigo = x.cod
ON CONFLICT (experiencia_id, competencia_id) DO NOTHING;

INSERT INTO public.experiencias_periodos (experiencia_id, periodo_evaluacion_id)
SELECT u.experiencia_id, c.bimestre_iv FROM uni7 u, ctx7 c WHERE c.bimestre_iv IS NOT NULL
ON CONFLICT DO NOTHING;

-- 2. Criterios de evaluación por competencia
INSERT INTO public.criterios_evaluacion (experiencia_id, competencia_id, descripcion, orden)
SELECT u.experiencia_id, c.id, x.descripcion, x.orden
FROM uni7 u
JOIN (VALUES
    ('MAT_CANTIDAD', 'Suma y resta precios en soles para saber cuánto cuesta y cuánto vuelto dar.', 1::smallint),
    ('MAT_CANTIDAD', 'Usa monedas y billetes didácticos o dibujos para comprobar su respuesta.', 2::smallint),
    ('MAT_CANTIDAD', 'Explica cómo resolvió el problema y por qué su respuesta tiene sentido.', 3::smallint),
    ('COM_LEE',      'Identifica los materiales y los pasos de un texto instructivo.', 1::smallint),
    ('COM_LEE',      'Explica para qué sirven las imágenes del texto.', 2::smallint),
    ('COM_ESCRIBE',  'Escribe el afiche pensando en quién lo va a leer.', 1::smallint),
    ('COM_ESCRIBE',  'Incluye qué, cuándo y dónde será la feria.', 2::smallint),
    ('COM_ESCRIBE',  'Revisa el uso de mayúsculas y signos de exclamación.', 3::smallint),
    ('CYT_INDAGA',   'Escribe una predicción sobre qué material resiste más y por qué.', 1::smallint),
    ('CYT_INDAGA',   'Registra en una tabla los resultados de la prueba.', 2::smallint),
    ('CYT_INDAGA',   'Compara sus resultados con su predicción.', 3::smallint),
    ('PS_ECONOMIA',  'Distingue entre lo que necesita y lo que quiere comprar.', 1::smallint),
    ('PS_ECONOMIA',  'Arma una lista de compras que no pasa del dinero disponible.', 2::smallint)
) AS x(cod, descripcion, orden) ON TRUE
JOIN public.competencias c ON c.codigo = x.cod
ON CONFLICT (experiencia_id, competencia_id, orden) DO NOTHING;

-- 3. Instrumentos: escala valorativa para Matemática y lista de cotejo para el afiche
INSERT INTO public.instrumentos_evaluacion (experiencia_id, nombre, tipo, descripcion)
SELECT u.experiencia_id, x.nombre, x.tipo, x.descr
FROM uni7 u, (VALUES
    ('Escala valorativa · cuentas de la feria', 'ESCALA_VALORACION', 'Un nivel por criterio y por estudiante. Es el instrumento que usa la IE.'),
    ('Lista de cotejo · el afiche de la feria', 'LISTA_COTEJO', 'Marca si cada criterio está o todavía no en el afiche del grupo.')
) AS x(nombre, tipo, descr)
WHERE NOT EXISTS (SELECT 1 FROM public.instrumentos_evaluacion i
                   WHERE i.experiencia_id = u.experiencia_id AND i.nombre = x.nombre);

INSERT INTO public.criterios_instrumento (instrumento_id, criterio_id, descripcion, orden)
SELECT i.id, ce.id, ce.descripcion, ce.orden
FROM public.instrumentos_evaluacion i
JOIN uni7 u ON u.experiencia_id = i.experiencia_id
JOIN public.competencias c ON c.codigo = CASE i.tipo WHEN 'ESCALA_VALORACION' THEN 'MAT_CANTIDAD' ELSE 'COM_ESCRIBE' END
JOIN public.criterios_evaluacion ce ON ce.experiencia_id = u.experiencia_id AND ce.competencia_id = c.id
ON CONFLICT (instrumento_id, orden) DO NOTHING;

INSERT INTO public.niveles_instrumento (criterio_instrumento_id, codigo, descripcion, orden)
SELECT ci.id, x.codigo, x.descripcion, x.orden
FROM public.criterios_instrumento ci
JOIN public.instrumentos_evaluacion i ON i.id = ci.instrumento_id
JOIN uni7 u ON u.experiencia_id = i.experiencia_id
JOIN (VALUES
    ('ESCALA_VALORACION', 'A',  'Lo logra por sí solo.', 1::smallint),
    ('ESCALA_VALORACION', 'B',  'Lo logra con apoyo o con el material delante.', 2::smallint),
    ('ESCALA_VALORACION', 'C',  'Todavía no lo logra.', 3::smallint),
    ('LISTA_COTEJO',      'Sí', 'Está en el afiche.', 1::smallint),
    ('LISTA_COTEJO',      'No', 'Todavía no está.', 2::smallint)
) AS x(tipo, codigo, descripcion, orden) ON x.tipo = i.tipo
ON CONFLICT (criterio_instrumento_id, codigo) DO NOTHING;

-- 4. Las sesiones. Las de la primera semana van en su clase del horario (día y hora);
--    las demás quedan sin fecha para que la docente las ubique.
INSERT INTO public.sesiones_planificadas
    (experiencia_id, numero_orden, titulo, proposito, duracion_minutos, estado,
     horario_id, fecha, aprobada_por, aprobada_at)
SELECT u.experiencia_id, x.n, x.titulo, x.prop, 90, x.estado,
       CASE WHEN libre THEN h.id END, CASE WHEN libre THEN x.fecha END,
       CASE WHEN x.estado = 'PUBLICADA' THEN c.tutora_id END,
       CASE WHEN x.estado = 'PUBLICADA' THEN TIMESTAMPTZ '2026-11-08 19:40:00-05' END
FROM uni7 u
CROSS JOIN ctx7 c
JOIN (VALUES
    (1::smallint,  '¿Cuánto cuesta hacer un juguete?', 'Sumar los precios de los materiales de un juguete.', 'PUBLICADA', DATE '2026-11-09', 1, TIME '08:00'),
    (2::smallint,  'Leemos cómo armar un juguete', 'Identificar los materiales y los pasos de un texto instructivo.', 'PUBLICADA', DATE '2026-11-09', 1, TIME '09:45'),
    (3::smallint,  '¿Qué necesitamos y qué queremos?', 'Distinguir lo necesario de lo deseado al comprar materiales.', 'BORRADOR', DATE '2026-11-09', 1, TIME '11:30'),
    (4::smallint,  'Damos vuelto en la feria', 'Calcular el vuelto restando el precio de lo que se paga.', 'PUBLICADA', DATE '2026-11-10', 2, TIME '08:00'),
    (5::smallint,  '¿Qué material resiste más?', 'Probar qué material reciclado soporta más peso.', 'BORRADOR', DATE '2026-11-10', 2, TIME '09:45'),
    (6::smallint,  'Planificamos el afiche de la feria', 'Planificar un afiche: para qué, para quién y qué datos lleva.', 'BORRADOR', DATE '2026-11-11', 3, TIME '08:00'),
    (7::smallint,  '¿Cuántos juguetes tenemos que vender?', 'Resolver problemas de agrupar y reiterar cantidades.', 'BORRADOR', DATE '2026-11-12', 4, TIME '08:00'),
    (8::smallint,  'Escribimos el afiche de la feria', 'Escribir el primer borrador del afiche.', 'BORRADOR', DATE '2026-11-13', 5, TIME '08:00'),
    (9::smallint,  'Probamos los juguetes y anotamos qué falla', 'Registrar qué falla en cada juguete y proponer mejoras.', 'BORRADOR', NULL, NULL, NULL),
    (10::smallint, 'Revisamos y corregimos el afiche', 'Revisar el afiche con la lista de cotejo.', 'BORRADOR', NULL, NULL, NULL),
    (11::smallint, 'Comparamos precios para no perder', 'Comparar lo que cuesta hacer un juguete con lo que se cobra.', 'BORRADOR', NULL, NULL, NULL),
    (12::smallint, 'Hacemos el presupuesto de la feria', 'Organizar ingresos y gastos de la feria.', 'BORRADOR', NULL, NULL, NULL),
    (13::smallint, 'Leemos los afiches de otros grados', 'Opinar sobre el propósito y las imágenes de un afiche.', 'BORRADOR', NULL, NULL, NULL),
    (14::smallint, '¿Cuánto tiempo atiende cada puesto?', 'Medir y comparar el tiempo en horas, media hora y cuarto de hora.', 'BORRADOR', NULL, NULL, NULL),
    (15::smallint, 'La feria: compramos y vendemos', 'Resolver compras y ventas reales durante la feria.', 'BORRADOR', NULL, NULL, NULL),
    (16::smallint, 'Contamos lo que reunimos', 'Agrupar lo reunido en centenas y millares con material base diez.', 'BORRADOR', NULL, NULL, NULL),
    (17::smallint, 'Escribimos a las familias cómo nos fue', 'Escribir una carta breve que cuente la feria.', 'BORRADOR', NULL, NULL, NULL)
) AS x(n, titulo, prop, estado, fecha, dia, hora) ON TRUE
LEFT JOIN public.horarios_seccion h
       ON h.seccion_id = c.seccion_id AND h.dia_semana = x.dia AND h.hora_inicio = x.hora
      AND h.vigente_hasta IS NULL
CROSS JOIN LATERAL (
    SELECT h.id IS NOT NULL AND NOT EXISTS (
        SELECT 1 FROM public.sesiones_planificadas o WHERE o.horario_id = h.id AND o.fecha = x.fecha)
) AS l(libre)
ON CONFLICT (experiencia_id, numero_orden) WHERE experiencia_id IS NOT NULL DO NOTHING;

INSERT INTO public.sesiones_competencias (sesion_id, competencia_id)
SELECT sp.id, c.id
FROM public.sesiones_planificadas sp
JOIN uni7 u ON u.experiencia_id = sp.experiencia_id
JOIN public.competencias c ON c.codigo = CASE
    WHEN sp.numero_orden IN (1, 4, 7, 11, 14, 15, 16) THEN 'MAT_CANTIDAD'
    WHEN sp.numero_orden IN (2, 13)                   THEN 'COM_LEE'
    WHEN sp.numero_orden IN (6, 8, 10, 17)            THEN 'COM_ESCRIBE'
    WHEN sp.numero_orden IN (5, 9)                    THEN 'CYT_INDAGA'
    ELSE 'PS_ECONOMIA' END
ON CONFLICT (sesion_id, competencia_id) DO NOTHING;

-- 5. Secuencia de las sesiones ya preparadas (1 a 6), con los pasos del proceso del área
INSERT INTO public.actividades_sesion
    (sesion_id, numero_orden, momento, titulo, instrucciones, duracion_minutos, paso_proceso_id)
SELECT sp.id, x.a, x.momento, x.titulo, x.instr, x.mins, pp.id
FROM public.sesiones_planificadas sp
JOIN uni7 u ON u.experiencia_id = sp.experiencia_id
JOIN (VALUES
    -- Sesión 1 · ¿Cuánto cuesta hacer un juguete?
    (1::smallint, 1::smallint, 'INICIO', 'Inicio de la sesión', 'Recuerdan dos normas: levantar la mano para opinar y cuidar el material del aula. La docente cuenta que el aula hará una feria de juguetes con material reciclado y pregunta qué juguetes podrían hacer y qué materiales necesitarían. Comunica el propósito: hoy vamos a calcular cuánto cuesta hacer un juguete.', 15::smallint, NULL::text, 'MAT_CANTIDAD'),
    (1, 2, 'DESARROLLO', 'Planteamiento del problema', 'Presenta en la pizarra la lista de materiales de un carrito: chapas S/ 2, palitos S/ 3, pegamento S/ 4 y pintura S/ 5. ¿Cuánto cuesta hacer un carrito?', 10, 'Planteamiento del problema', 'MAT_CANTIDAD'),
    (1, 3, 'DESARROLLO', 'Familiarización con el problema', 'En parejas identifican los datos y lo que se pregunta, y estiman si costará más o menos de S/ 10.', 10, 'Familiarización con el problema', 'MAT_CANTIDAD'),
    (1, 4, 'DESARROLLO', 'Búsqueda y ejecución de la estrategia', 'En grupos de cuatro suman los precios con monedas y billetes didácticos o con dibujos, y anotan cómo lo hicieron.', 20, 'Búsqueda y ejecución de la estrategia', 'MAT_CANTIDAD'),
    (1, 5, 'DESARROLLO', 'Socialización de representaciones', 'Los grupos muestran sus resultados en la pizarra y comparan sus estrategias.', 10, 'Socialización de representaciones', 'MAT_CANTIDAD'),
    (1, 6, 'DESARROLLO', 'Formalización y reflexión', 'Concluyen con la docente que para saber cuánto cuesta todo se agregan los precios, y que ayuda juntar primero los que suman 10.', 10, 'Formalización y reflexión', 'MAT_CANTIDAD'),
    (1, 7, 'CIERRE', 'Cierre de la sesión', 'De forma individual calculan cuánto cuesta otro juguete de la lista. Responden: ¿qué aprendimos hoy?, ¿qué fue lo más difícil?', 15, NULL, 'MAT_CANTIDAD'),
    -- Sesión 2 · Leemos cómo armar un juguete
    (2, 1, 'INICIO', 'Inicio de la sesión', 'Recuerdan las normas del aula. La docente muestra un trompo hecho con una chapa y pregunta: ¿cómo creen que se hizo? Comunica el propósito: hoy vamos a leer un texto instructivo para saber cómo armar un juguete.', 15, NULL, 'COM_LEE'),
    (2, 2, 'DESARROLLO', 'Antes de la lectura', 'Observan el título y las imágenes del texto y predicen de qué tratará. La docente anota las predicciones en la pizarra.', 15, 'Antes de la lectura', 'COM_LEE'),
    (2, 3, 'DESARROLLO', 'Durante la lectura', 'En parejas leen «Cómo hacer un trompo con una chapa». Subrayan con un color los materiales y con otro los pasos.', 25, 'Durante la lectura', 'COM_LEE'),
    (2, 4, 'DESARROLLO', 'Después de la lectura', 'En grupos ordenan los pasos con tarjetas, explican para qué sirven las imágenes y comparan con sus predicciones.', 20, 'Después de la lectura', 'COM_LEE'),
    (2, 5, 'CIERRE', 'Cierre de la sesión', 'Responden: ¿qué partes tiene un texto instructivo?, ¿cómo nos ayudaron las imágenes? Para la casa: traer chapas y botellas limpias.', 15, NULL, 'COM_LEE'),
    -- Sesión 3 · ¿Qué necesitamos y qué queremos?
    (3, 1, 'INICIO', 'Inicio de la sesión', 'La docente muestra dos listas: lo que un juguete necesita para funcionar y lo que sería bonito tener. Pregunta: si el dinero no alcanza, ¿qué compramos primero? Comunica el propósito.', 15, NULL, 'PS_ECONOMIA'),
    (3, 2, 'DESARROLLO', 'Problematización', 'En grupos discuten un caso: el aula tiene S/ 30 para materiales y la lista suma S/ 45. ¿Qué dejamos de comprar?', 20, 'Problematización', 'PS_ECONOMIA'),
    (3, 3, 'DESARROLLO', 'Análisis de información', 'Clasifican los materiales en «necesitamos» y «queremos» y explican cada decisión.', 25, 'Análisis de información', 'PS_ECONOMIA'),
    (3, 4, 'DESARROLLO', 'Toma de decisiones', 'Acuerdan una lista de compras que no pase de S/ 30 y la presentan al aula.', 15, 'Toma de decisiones', 'PS_ECONOMIA'),
    (3, 5, 'CIERRE', 'Cierre de la sesión', 'Reflexionan: ¿en qué compras de la casa pasa lo mismo?', 15, NULL, 'PS_ECONOMIA'),
    -- Sesión 4 · Damos vuelto en la feria
    (4, 1, 'INICIO', 'Inicio de la sesión', 'Saludan y recuerdan dos normas: levantar la mano para opinar y cuidar las monedas del aula. La docente muestra un carrito de chapas con su precio, S/ 6, y pregunta: si me pagan con S/ 10, ¿cuánto vuelto doy? Comunica el propósito: hoy vamos a calcular el vuelto en la feria, y presenta los tres criterios.', 10, NULL, 'MAT_CANTIDAD'),
    (4, 2, 'DESARROLLO', 'Planteamiento del problema', 'Presenta el problema en la pizarra: en la feria, una niña compra un yoyo de cartón a S/ 4 y un carrito de chapas a S/ 6, y paga con un billete de S/ 20. ¿Cuánto vuelto recibe?', 10, 'Planteamiento del problema', 'MAT_CANTIDAD'),
    (4, 3, 'DESARROLLO', 'Familiarización con el problema', 'En parejas responden en su cuaderno: ¿qué compró?, ¿con cuánto pagó?, ¿qué nos pide averiguar? Subrayan los datos.', 10, 'Familiarización con el problema', 'MAT_CANTIDAD'),
    (4, 4, 'DESARROLLO', 'Búsqueda y ejecución de la estrategia', 'En grupos de cuatro representan la compra y el pago con monedas y billetes didácticos. Prueban dos caminos: completar desde lo que cuesta hasta S/ 20, o sumar los precios y quitarlos de S/ 20. La docente acompaña con preguntas.', 20, 'Búsqueda y ejecución de la estrategia', 'MAT_CANTIDAD'),
    (4, 5, 'DESARROLLO', 'Socialización de representaciones', 'Cada grupo muestra en la pizarra cómo lo resolvió, con dibujos de monedas o con números, y comparan los caminos.', 10, 'Socialización de representaciones', 'MAT_CANTIDAD'),
    (4, 6, 'DESARROLLO', 'Formalización y reflexión', 'Concluyen con la docente: el vuelto es lo que se paga menos lo que cuesta, y se comprueba sumando el vuelto al precio. Lo anotan en el cuaderno.', 10, 'Formalización y reflexión', 'MAT_CANTIDAD'),
    (4, 7, 'DESARROLLO', 'Planteamiento de otras situaciones', 'De forma individual resuelven la ficha: tres compras de la feria pagadas con billetes distintos.', 10, 'Planteamiento de otras situaciones', 'MAT_CANTIDAD'),
    (4, 8, 'CIERRE', 'Cierre de la sesión', 'Metacognición: ¿qué aprendimos hoy?, ¿cómo comprobamos que el vuelto estaba bien?, ¿dónde lo usaremos? Se recogen las fichas como evidencia.', 10, NULL, 'MAT_CANTIDAD'),
    -- Sesión 5 · ¿Qué material resiste más?
    (5, 1, 'INICIO', 'Inicio de la sesión', 'Recuerdan las normas para usar materiales con cuidado. La docente pregunta: ¿por qué algunos juguetes se rompen rápido? Comunica el propósito: hoy vamos a probar qué material resiste más.', 10, NULL, 'CYT_INDAGA'),
    (5, 2, 'DESARROLLO', 'Planteamiento del problema', 'Plantea la pregunta: para la base de un carrito, ¿qué resiste más peso: cartón, plástico de botella o tapas de madera?', 10, 'Planteamiento del problema', 'CYT_INDAGA'),
    (5, 3, 'DESARROLLO', 'Planteamiento de hipótesis', 'En grupos escriben su predicción y por qué lo creen.', 10, 'Planteamiento de hipótesis', 'CYT_INDAGA'),
    (5, 4, 'DESARROLLO', 'Elaboración del plan de acción', 'Acuerdan cómo probarlo: el mismo tamaño de cada material y monedas encima, una por una, hasta que se doble.', 15, 'Elaboración del plan de acción', 'CYT_INDAGA'),
    (5, 5, 'DESARROLLO', 'Recojo de datos y análisis de resultados', 'Hacen la prueba y registran en una tabla cuántas monedas soportó cada material.', 25, 'Recojo de datos y análisis de resultados', 'CYT_INDAGA'),
    (5, 6, 'DESARROLLO', 'Estructuración del saber construido', 'Comparan los resultados con sus predicciones y concluyen qué material conviene para la base.', 10, 'Estructuración del saber construido', 'CYT_INDAGA'),
    (5, 7, 'CIERRE', 'Evaluación y comunicación', 'Cada grupo cuenta su conclusión. Responden: ¿qué haríamos distinto si repetimos la prueba?', 10, 'Evaluación y comunicación', 'CYT_INDAGA'),
    -- Sesión 6 · Planificamos el afiche de la feria
    (6, 1, 'INICIO', 'Inicio de la sesión', 'Observan afiches de ferias del barrio y comentan para qué sirven. Comunica el propósito: hoy vamos a planificar el afiche que invitará a las familias.', 15, NULL, 'COM_ESCRIBE'),
    (6, 2, 'DESARROLLO', 'Planificación', 'En grupos completan el plan de escritura: ¿para qué escribimos?, ¿quién lo leerá?, ¿qué datos no pueden faltar: qué, cuándo y dónde?, ¿qué imagen usaremos?', 45, 'Planificación', 'COM_ESCRIBE'),
    (6, 3, 'DESARROLLO', 'Textualización', 'Escriben un primer borrador del mensaje principal del afiche.', 20, 'Textualización', 'COM_ESCRIBE'),
    (6, 4, 'CIERRE', 'Cierre de la sesión', 'Intercambian su plan con otro grupo y reciben una sugerencia.', 10, NULL, 'COM_ESCRIBE')
) AS x(ses, a, momento, titulo, instr, mins, paso, comp) ON sp.numero_orden = x.ses
-- Varios procesos base comparten nombres de paso: se toma el de la competencia de la sesión.
LEFT JOIN public.pasos_proceso_didactico pp ON pp.nombre = x.paso
    AND pp.proceso_id = (SELECT p.id FROM public.procesos_didacticos p
                         JOIN public.competencias c ON c.id = p.competencia_id
                         WHERE c.codigo = x.comp AND p.institucion_id IS NULL
                         ORDER BY p.id LIMIT 1)
ON CONFLICT (sesion_id, numero_orden) DO NOTHING;

-- 6. DUA, enfoque, evidencia y materiales de las sesiones preparadas
INSERT INTO public.sesiones_dua (sesion_id, pauta_dua_id, descripcion)
SELECT sp.id, pd.id, x.descr
FROM public.sesiones_planificadas sp
JOIN uni7 u ON u.experiencia_id = sp.experiencia_id
JOIN (VALUES
    (4::smallint, 'REPRESENTACION',   'Monedas y billetes didácticos, y el problema dibujado en la pizarra.'),
    (4,           'ACCION_EXPRESION', 'Pueden resolver con el material, con dibujos o con números.'),
    (4,           'COMPROMISO',       'Los precios son los de sus propios juguetes de la feria.'),
    (5,           'REPRESENTACION',   'Los materiales a la vista y una tabla con dibujos para registrar.'),
    (5,           'ACCION_EXPRESION', 'Pueden contar el resultado oralmente o registrarlo en la tabla.'),
    (1,           'REPRESENTACION',   'La lista de materiales con su precio y monedas didácticas.')
) AS x(ses, cod, descr) ON sp.numero_orden = x.ses
JOIN public.pautas_dua pd ON pd.codigo = x.cod
ON CONFLICT (sesion_id, pauta_dua_id) DO NOTHING;

INSERT INTO public.sesiones_enfoques (sesion_id, enfoque_id, accion_observable)
SELECT sp.id, et.id, x.accion
FROM public.sesiones_planificadas sp
JOIN uni7 u ON u.experiencia_id = sp.experiencia_id
JOIN (VALUES
    (4::smallint, 'EBC', 'Los estudiantes acuerdan precios justos para reunir fondos para la chocolatada.'),
    (5,           'EA',  'Los estudiantes reutilizan materiales que el barrio desecha.')
) AS x(ses, cod, accion) ON sp.numero_orden = x.ses
JOIN public.enfoques_transversales et ON et.codigo = x.cod
ON CONFLICT (sesion_id, enfoque_id) DO NOTHING;

INSERT INTO public.evidencias_previstas (experiencia_id, sesion_id, descripcion, formato, requiere_entrega)
SELECT u.experiencia_id, sp.id, x.descr, x.formato, x.entrega
FROM public.sesiones_planificadas sp
JOIN uni7 u ON u.experiencia_id = sp.experiencia_id
JOIN (VALUES
    (1::smallint, 'Cálculo del costo de un juguete, con la estrategia usada.', 'ESCRITA', true),
    (2,           'Pasos del texto ordenados y explicación de las imágenes.', 'ORAL', false),
    (4,           'Ficha con tres problemas de vuelto resueltos y cómo comprobó cada uno.', 'ESCRITA', true),
    (5,           'Tabla con los resultados de la prueba y la conclusión del grupo.', 'ESCRITA', true),
    (6,           'Plan de escritura del afiche completado por el grupo.', 'PRODUCTO', true)
) AS x(ses, descr, formato, entrega) ON sp.numero_orden = x.ses
WHERE NOT EXISTS (SELECT 1 FROM public.evidencias_previstas ev WHERE ev.sesion_id = sp.id);

INSERT INTO public.materiales_educativos (institucion_id, nombre, tipo, es_estructurado_minedu)
SELECT c.institucion_id, x.nombre, x.tipo, x.minedu
FROM ctx7 c, (VALUES
    ('Monedas y billetes didácticos', 'CONCRETO', true),
    ('Chapas, botellas y cartones limpios', 'FUNGIBLE', false),
    ('Juguetes reciclados con su precio', 'CONCRETO', false),
    ('Texto instructivo impreso', 'IMPRESO', false),
    ('Ficha de aplicación impresa', 'IMPRESO', false),
    ('Papelógrafos y plumones', 'FUNGIBLE', false)
) AS x(nombre, tipo, minedu)
WHERE NOT EXISTS (SELECT 1 FROM public.materiales_educativos m WHERE m.nombre = x.nombre);

INSERT INTO public.sesiones_materiales (sesion_id, material_id, cantidad, caracter, desempeno_id)
SELECT sp.id, m.id, x.cant, 'SUGERIDO', NULL
FROM public.sesiones_planificadas sp
JOIN uni7 u ON u.experiencia_id = sp.experiencia_id
JOIN (VALUES
    (1::smallint, 'Monedas y billetes didácticos', 7::smallint),
    (1,           'Papelógrafos y plumones', 7),
    (2,           'Texto instructivo impreso', 13),
    (3,           'Papelógrafos y plumones', 7),
    (4,           'Monedas y billetes didácticos', 7),
    (4,           'Juguetes reciclados con su precio', 4),
    (4,           'Ficha de aplicación impresa', 25),
    (5,           'Chapas, botellas y cartones limpios', 7),
    (5,           'Monedas y billetes didácticos', 7),
    (6,           'Papelógrafos y plumones', 7)
) AS x(ses, nombre, cant) ON sp.numero_orden = x.ses
JOIN public.materiales_educativos m ON m.nombre = x.nombre
WHERE NOT EXISTS (
    SELECT 1 FROM public.sesiones_materiales sm WHERE sm.sesion_id = sp.id AND sm.material_id = m.id);

COMMIT;
