-- ============================================================================
-- Completa el documento de la unidad «Hacemos juguetes para la feria del aula»
-- en todas las secciones que la tienen (4.º B de seed_unidad_feria.sql; 4.º A y
-- 4.º C de seed_testeo.sql).
--
-- La unidad real trae, para cada competencia que trabaja, criterios, evidencia e
-- instrumento, y dos enfoques transversales para toda la unidad (unidades de 4.º
-- revisadas en investigacion/, solo en agregado). La semilla los tenía para 5 de las
-- 15 competencias: las sesiones de las otras 10 salían sin criterios ni instrumento,
-- y ninguna con enfoque.
--
-- Datos sintéticos, escritos a partir de la situación de la feria y de los títulos de
-- las sesiones de seed_testeo.sql. No se copia nada del material comercial ni del de
-- la docente. Los desempeños de 4.º no se tocan: salen del Programa Curricular
-- (migración 20261019001200) y los que faltan siguen pendientes de extraer.
--
-- Corre después de seed_testeo.sql. Se puede correr varias veces y sobre una base ya
-- usada: solo agrega lo que falta y no pisa lo que la docente cambió en la app.
-- ============================================================================

BEGIN;

CREATE TEMP TABLE unidades_feria AS
SELECT e.id AS experiencia_id
  FROM public.experiencias_aprendizaje e
 WHERE e.titulo = 'Hacemos juguetes para la feria del aula';

-- 0. Datos informativos: la UGEL de la IE simulada
UPDATE public.instituciones_educativas SET ugel = 'UGEL Demo'
 WHERE codigo_modular = 'DEMO-EDUFAST' AND ugel IS NULL;

-- 1. La pregunta orientadora sale de la situación significativa, que la traía al final.
UPDATE public.experiencias_aprendizaje e
   SET pregunta_orientadora = '¿Cómo hacemos juguetes que duren, cuánto cobramos y cómo invitamos a las familias?',
       situacion_significativa = rtrim(replace(e.situacion_significativa,
           '¿Cómo hacemos juguetes que duren, cuánto cobramos y cómo invitamos a las familias?', ''))
  FROM unidades_feria u
 WHERE e.id = u.experiencia_id AND e.pregunta_orientadora IS NULL;

-- 2. Por competencia: propósito, evidencia y criterios. Solo para las competencias que
--    la unidad ya trabaja; las de 4.º B son 5, las de 4.º A y 4.º C, 15.
CREATE TEMP TABLE documento_feria (cod text, proposito text, evidencia text, instrumento text, tipo text, criterios text[]);
INSERT INTO documento_feria VALUES
('MAT_CANTIDAD', NULL,
 'Cálculos del costo, el precio y el vuelto de los juguetes de la feria.',
 NULL, NULL, NULL),
('MAT_DATOS',
 'Organizar en tablas y gráficos de barras los juguetes que se hacen y los que se venden.',
 'Tabla de los juguetes que hará cada grupo y gráfico de barras de lo vendido.',
 'Lista de cotejo · tabla y gráfico de la feria', 'LISTA_COTEJO',
 ARRAY['Organiza en una tabla de doble entrada los juguetes que hará cada grupo.',
       'Representa en un gráfico de barras cuántos juguetes de cada tipo se vendieron.',
       'Lee el gráfico para decir qué juguete se vendió más y cuál menos.']),
('COM_ORAL',
 'Dialogar para organizar la feria y ofrecer los juguetes a quienes la visitan.',
 'Presentación oral de su juguete a las familias en la feria.',
 'Lista de cotejo · ofrecemos nuestros juguetes', 'LISTA_COTEJO',
 ARRAY['Expresa sus ideas sobre la feria con claridad y en orden.',
       'Escucha a sus compañeros y responde a lo que dicen.',
       'Ofrece su juguete adecuando el volumen de voz y los gestos a quien le compra.']),
('COM_LEE', NULL,
 'Materiales y pasos identificados en el texto instructivo de un juguete.',
 'Lista de cotejo · leemos instructivos', 'LISTA_COTEJO', NULL),
('COM_ESCRIBE', NULL,
 'Afiche de la feria y carta de invitación a las familias, revisados.',
 NULL, NULL, NULL),
('PS_CONVIVE',
 'Organizarse en comisiones y acordar normas para atender la feria con respeto.',
 'Cartel de acuerdos de la feria y autoevaluación del trabajo en su comisión.',
 'Lista de cotejo · acuerdos y comisiones', 'LISTA_COTEJO',
 ARRAY['Propone acuerdos para organizar la feria y respeta los que se tomaron.',
       'Cumple la tarea de su comisión y ayuda a quien lo necesita.',
       'Dialoga para resolver los desacuerdos del grupo sin ofender a nadie.']),
('PS_AMBIENTE',
 'Reconocer cómo reutilizar materiales del barrio reduce la basura de la comunidad.',
 'Lista de materiales reutilizados y lo que se evitó botar.',
 'Lista de cotejo · reutilizamos materiales', 'LISTA_COTEJO',
 ARRAY['Identifica qué residuos del barrio se pueden reutilizar para hacer juguetes.',
       'Explica cómo reutilizar materiales reduce la basura de su comunidad.']),
('PS_ECONOMIA', NULL,
 'Presupuesto de la feria y lista de compras que no pasa del dinero disponible.',
 'Lista de cotejo · presupuesto de la feria', 'LISTA_COTEJO', NULL),
('CYT_INDAGA', NULL,
 'Tabla con los resultados de la prueba de materiales y la conclusión del grupo.',
 'Lista de cotejo · probamos los materiales', 'LISTA_COTEJO', NULL),
('CYT_EXPLICA',
 'Clasificar los materiales por sus propiedades y explicar cómo funciona un juguete.',
 'Cuadro de clasificación de los materiales y explicación de cómo funciona su juguete.',
 'Lista de cotejo · propiedades de los materiales', 'LISTA_COTEJO',
 ARRAY['Clasifica los materiales según sean rígidos o flexibles, y resistentes o frágiles.',
       'Explica con sus palabras qué hace que su juguete se mueva o funcione.']),
('CYT_DISENA',
 'Diseñar, construir y mejorar un juguete con material reciclado que dure.',
 'Diseño dibujado del juguete y prototipo con las mejoras que le hizo.',
 'Lista de cotejo · diseño y prototipo', 'LISTA_COTEJO',
 ARRAY['Dibuja el diseño de su juguete con sus partes y los materiales que usará.',
       'Construye el prototipo siguiendo su diseño.',
       'Prueba el juguete, anota qué falla y propone cómo mejorarlo.']),
('AYC_CREA',
 'Decorar los juguetes y el letrero del puesto combinando colores, formas y texturas.',
 'Juguete decorado y letrero del puesto de su grupo.',
 'Lista de cotejo · decoramos para la feria', 'LISTA_COTEJO',
 ARRAY['Combina colores, formas y texturas para decorar su juguete.',
       'Planifica el letrero del puesto antes de elaborarlo.',
       'Explica qué elementos usó y por qué los eligió.']),
('AYC_APRECIA',
 'Apreciar juguetes tradicionales del Perú y lo que cuentan del lugar de donde vienen.',
 'Comentario oral sobre un juguete tradicional del Perú.',
 'Lista de cotejo · juguetes tradicionales', 'LISTA_COTEJO',
 ARRAY['Describe la forma, los materiales y los colores de un juguete tradicional.',
       'Comenta de qué lugar viene el juguete y qué cuenta de quienes lo hacen.']),
('ER_IDENTIDAD',
 'Reconocer en María una actitud de confianza y de servicio a los demás.',
 'Compromiso personal, escrito o dibujado, para servir en su familia.',
 'Lista de cotejo · mi compromiso', 'LISTA_COTEJO',
 ARRAY['Reconoce en el relato de María una actitud de confianza y servicio.',
       'Relaciona esa actitud con algo que puede hacer en su familia.']),
('ER_ENCUENTRO',
 'Vivir el Adviento compartiendo con los demás, como enseñó Jesús.',
 'Acción para compartir en Navidad y participación en la celebración del aula.',
 'Lista de cotejo · Adviento y Navidad', 'LISTA_COTEJO',
 ARRAY['Explica el sentido del Adviento como tiempo de preparación.',
       'Propone una acción para compartir con los demás en Navidad.',
       'Participa con respeto en la celebración del aula.']);

UPDATE public.experiencias_competencias ec
   SET proposito_especifico = COALESCE(ec.proposito_especifico, d.proposito),
       evidencia = COALESCE(ec.evidencia, d.evidencia)
  FROM unidades_feria u, documento_feria d, public.competencias c
 WHERE ec.experiencia_id = u.experiencia_id
   AND c.id = ec.competencia_id AND c.codigo = d.cod
   AND (ec.evidencia IS NULL OR (ec.proposito_especifico IS NULL AND d.proposito IS NOT NULL));

INSERT INTO public.criterios_evaluacion (experiencia_id, competencia_id, descripcion, orden)
SELECT ec.experiencia_id, ec.competencia_id, x.descripcion, x.orden::smallint
  FROM unidades_feria u
  JOIN public.experiencias_competencias ec ON ec.experiencia_id = u.experiencia_id
  JOIN public.competencias c ON c.id = ec.competencia_id
  JOIN documento_feria d ON d.cod = c.codigo AND d.criterios IS NOT NULL
 CROSS JOIN LATERAL unnest(d.criterios) WITH ORDINALITY AS x(descripcion, orden)
 WHERE NOT EXISTS (SELECT 1 FROM public.criterios_evaluacion ce
                    WHERE ce.experiencia_id = ec.experiencia_id AND ce.competencia_id = ec.competencia_id)
ON CONFLICT (experiencia_id, competencia_id, orden) DO NOTHING;

-- 3. Un instrumento por competencia que todavía no lo tiene, con sus criterios y niveles
INSERT INTO public.instrumentos_evaluacion (experiencia_id, nombre, tipo, descripcion)
SELECT ec.experiencia_id, d.instrumento, d.tipo, 'Marca si cada criterio se logra o todavía no.'
  FROM unidades_feria u
  JOIN public.experiencias_competencias ec ON ec.experiencia_id = u.experiencia_id
  JOIN public.competencias c ON c.id = ec.competencia_id
  JOIN documento_feria d ON d.cod = c.codigo AND d.instrumento IS NOT NULL
 WHERE NOT EXISTS (SELECT 1 FROM public.instrumentos_evaluacion i
                    WHERE i.experiencia_id = ec.experiencia_id AND i.nombre = d.instrumento)
   AND NOT EXISTS (SELECT 1 FROM public.instrumentos_evaluacion i
                     JOIN public.criterios_instrumento ci ON ci.instrumento_id = i.id
                     JOIN public.criterios_evaluacion ce ON ce.id = ci.criterio_id
                    WHERE i.experiencia_id = ec.experiencia_id AND ce.competencia_id = ec.competencia_id);

INSERT INTO public.criterios_instrumento (instrumento_id, criterio_id, descripcion, orden)
SELECT i.id, ce.id, ce.descripcion, ce.orden
  FROM unidades_feria u
  JOIN public.instrumentos_evaluacion i ON i.experiencia_id = u.experiencia_id
  JOIN documento_feria d ON d.instrumento = i.nombre
  JOIN public.competencias c ON c.codigo = d.cod
  JOIN public.criterios_evaluacion ce ON ce.experiencia_id = u.experiencia_id AND ce.competencia_id = c.id
ON CONFLICT (instrumento_id, orden) DO NOTHING;

INSERT INTO public.niveles_instrumento (criterio_instrumento_id, codigo, descripcion, orden)
SELECT ci.id, x.codigo, x.descripcion, x.orden
  FROM unidades_feria u
  JOIN public.instrumentos_evaluacion i ON i.experiencia_id = u.experiencia_id
  JOIN documento_feria d ON d.instrumento = i.nombre
  JOIN public.criterios_instrumento ci ON ci.instrumento_id = i.id
 CROSS JOIN (VALUES ('Sí', 'Lo logra.', 1::smallint),
                    ('No', 'Todavía no lo logra.', 2::smallint)) AS x(codigo, descripcion, orden)
ON CONFLICT (criterio_instrumento_id, codigo) DO NOTHING;

-- 4. Enfoques de la unidad: la feria reúne fondos para todos y reutiliza lo que el barrio bota.
INSERT INTO public.experiencias_enfoques (experiencia_id, enfoque_id, valores, actitudes)
SELECT u.experiencia_id, et.id, x.valores, x.actitudes
  FROM unidades_feria u
 CROSS JOIN (VALUES
    ('EBC', E'Solidaridad\nResponsabilidad',
     E'Comparten materiales y tareas con su comisión para que la feria salga bien para todos.\n'
     'Asumen lo que les toca para reunir los fondos de la chocolatada del aula.'),
    ('EA',  E'Solidaridad planetaria y equidad intergeneracional\nRespeto a toda forma de vida',
     E'Reutilizan botellas, chapas y cartones que el barrio desecha.\n'
     'Separan lo que todavía sirve de lo que es basura y dejan limpio su espacio de trabajo.')
 ) AS x(cod, valores, actitudes)
  JOIN public.enfoques_transversales et ON et.codigo = x.cod
ON CONFLICT (experiencia_id, enfoque_id) DO NOTHING;

-- 5. Cada sesión sin enfoque toma uno de la unidad: el ambiental si trabaja con materiales
--    o el entorno, el del bien común en las demás (incluida Tutoría, que no tiene competencia).
INSERT INTO public.sesiones_enfoques (sesion_id, enfoque_id, accion_observable)
SELECT sp.id, et.id,
       CASE et.codigo
           WHEN 'EA' THEN 'Los estudiantes reutilizan materiales que el barrio desecha y dejan limpio su espacio.'
           ELSE 'Los estudiantes comparten materiales y tareas para que la feria salga bien para todos.'
       END
  FROM unidades_feria u
  JOIN public.sesiones_planificadas sp ON sp.experiencia_id = u.experiencia_id AND sp.estado <> 'ARCHIVADA'
  JOIN public.enfoques_transversales et
       ON et.codigo = CASE WHEN EXISTS (SELECT 1 FROM public.sesiones_competencias sc
                                          JOIN public.competencias c ON c.id = sc.competencia_id
                                         WHERE sc.sesion_id = sp.id
                                           AND c.codigo IN ('PS_AMBIENTE', 'CYT_INDAGA', 'CYT_EXPLICA', 'CYT_DISENA', 'AYC_CREA'))
                           THEN 'EA' ELSE 'EBC' END
 WHERE NOT EXISTS (SELECT 1 FROM public.sesiones_enfoques se WHERE se.sesion_id = sp.id);

COMMIT;
