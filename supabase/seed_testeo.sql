-- ============================================================================
-- Escenario para el testeo con docentes: las dos últimas unidades del año en
-- dos secciones de 4.º, cada una con su docente.
--
--   4.º A  docente que YA preparó la unidad 8: todas sus sesiones aprobadas.
--   4.º C  docente que prepara la unidad 8 durante el testeo: sin contenido.
--   En las dos, la unidad 7 ya se dictó: sus clases figuran como logradas.
--
-- Unidad 7  «Repartimos de forma justa en la olla común del barrio»  26-oct a 20-nov
-- Unidad 8  «Hacemos juguetes para la feria del aula»                23-nov a 18-dic
-- El 18-dic es el último día lectivo de la RM N.º 501-2025-MINEDU (Tabla 1); el
-- adelanto por El Niño solo rige en Tumbes, Piura, La Libertad y Lambayeque.
-- El 8 y el 9 de diciembre son feriados nacionales (el 9, por la Ley N.º 31381).
--
-- Cada clase de la tutora tiene su sesión: 13 bloques por semana, 52 en la
-- unidad 7 y 47 en la 8 (los feriados quitan 5). Los títulos siguen la forma de
-- las unidades del Minedu: verbo en primera persona plural o pregunta.
--
-- Corre después de seed.sql, seed_primaria.sql y seed_unidad_feria.sql, de la
-- que copia la situación, los propósitos, los criterios y los instrumentos.
-- Los correos de las dos docentes NO se escriben aquí: se pasan al aplicarla.
--
--   psql ... -v usuario_a=nombre.apellido -v usuario_c=otro -f seed_testeo.sql
--
-- Sin variables quedan testeo.a@ y testeo.c@. El dominio y la contraseña son
-- los de la demo. Datos sintéticos: ningún estudiante real.
-- El contenido de las sesiones lo genera la app (supabase/testeo_preparar.sh).
-- ============================================================================

\set ON_ERROR_STOP on
\if :{?usuario_a}
\else
\set usuario_a testeo.a
\endif
\if :{?usuario_c}
\else
\set usuario_c testeo.c
\endif

BEGIN;

CREATE TEMP TABLE cfg_testeo AS
SELECT :'usuario_a'::text AS usuario_a, :'usuario_c'::text AS usuario_c;

-- Los títulos de las sesiones: unidad, área, n.º de clase del área en la unidad,
-- título y competencia (Tutoría no tiene competencias en el CNEB).
CREATE TEMP TABLE titulos_testeo (u smallint, area text, k int, titulo text, comp text);
INSERT INTO titulos_testeo VALUES
-- Unidad 7: olla común (fracciones, texto instructivo, alimentación, economía)
(7,'Matemática',1,'¿Nos tocó igual a todos?','MAT_CANTIDAD'),
(7,'Matemática',2,'Partimos la unidad con las tiras','MAT_CANTIDAD'),
(7,'Matemática',3,'Representamos fracciones con dibujos y gráficos','MAT_CANTIDAD'),
(7,'Matemática',4,'Comparamos fracciones para saber si el reparto fue justo','MAT_CANTIDAD'),
(7,'Matemática',5,'Encontramos fracciones equivalentes al repartir','MAT_CANTIDAD'),
(7,'Matemática',6,'Fracciones en la receta','MAT_CANTIDAD'),
(7,'Matemática',7,'Resolvemos problemas de reparto con fracciones','MAT_CANTIDAD'),
(7,'Matemática',8,'Repartos que no son iguales','MAT_CANTIDAD'),
(7,'Matemática',9,'Sumamos fracciones de igual denominador','MAT_CANTIDAD'),
(7,'Matemática',10,'Restamos fracciones de igual denominador','MAT_CANTIDAD'),
(7,'Matemática',11,'Resolvemos problemas de la olla común con fracciones','MAT_CANTIDAD'),
(7,'Matemática',12,'Cerramos lo que aprendimos de fracciones','MAT_CANTIDAD'),
(7,'Comunicación',1,'Conversamos sobre la olla común de nuestro barrio','COM_ORAL'),
(7,'Comunicación',2,'Leemos una receta para saber cómo se organiza','COM_LEE'),
(7,'Comunicación',3,'Identificamos las partes de un texto instructivo','COM_LEE'),
(7,'Comunicación',4,'Planificamos la receta de la olla común','COM_ESCRIBE'),
(7,'Comunicación',5,'Escribimos la receta de la olla común','COM_ESCRIBE'),
(7,'Comunicación',6,'Usamos conectores de secuencia en la receta','COM_ESCRIBE'),
(7,'Comunicación',7,'Revisamos y corregimos la receta','COM_ESCRIBE'),
(7,'Comunicación',8,'Preparamos una entrevista a quienes cocinan en la olla común','COM_ORAL'),
(7,'Comunicación',9,'Leemos noticias sobre ollas comunes del Perú','COM_LEE'),
(7,'Comunicación',10,'Publicamos el recetario del aula','COM_ESCRIBE'),
(7,'Comunicación',11,'Exponemos cómo se organiza la olla común','COM_ORAL'),
(7,'Comunicación',12,'Contamos a las familias lo que hicimos','COM_ESCRIBE'),
(7,'Ciencia y Tecnología',1,'¿Por qué se malogran los alimentos?','CYT_INDAGA'),
(7,'Ciencia y Tecnología',2,'Planteamos hipótesis sobre cómo conservar los alimentos','CYT_INDAGA'),
(7,'Ciencia y Tecnología',3,'Experimentamos con la conservación de alimentos','CYT_INDAGA'),
(7,'Ciencia y Tecnología',4,'Registramos y analizamos los resultados del experimento','CYT_INDAGA'),
(7,'Ciencia y Tecnología',5,'Conocemos los grupos de alimentos y sus nutrientes','CYT_EXPLICA'),
(7,'Ciencia y Tecnología',6,'¿Qué alimentos necesita nuestro cuerpo cada día?','CYT_EXPLICA'),
(7,'Ciencia y Tecnología',7,'Comprobamos si el menú de la olla común es balanceado','CYT_EXPLICA'),
(7,'Ciencia y Tecnología',8,'Proponemos un menú nutritivo para la olla común','CYT_EXPLICA'),
(7,'Personal Social',1,'¿Qué es una olla común y por qué existe?','PS_CONVIVE'),
(7,'Personal Social',2,'Las organizaciones de nuestro barrio trabajan por el bien común','PS_CONVIVE'),
(7,'Personal Social',3,'¿Cuánto costó la olla común?','PS_ECONOMIA'),
(7,'Personal Social',4,'Comparamos precios del mercado','PS_ECONOMIA'),
(7,'Personal Social',5,'Registramos los ingresos y gastos de la olla común','PS_ECONOMIA'),
(7,'Personal Social',6,'Elaboramos un presupuesto para la olla común','PS_ECONOMIA'),
(7,'Personal Social',7,'Proponemos acuerdos para repartir con justicia','PS_CONVIVE'),
(7,'Personal Social',8,'Reconocemos el trabajo solidario de nuestra comunidad','PS_CONVIVE'),
(7,'Arte y Cultura',1,'Observamos murales que cuentan historias de la comunidad','AYC_APRECIA'),
(7,'Arte y Cultura',2,'Planificamos un mural sobre la olla común','AYC_CREA'),
(7,'Arte y Cultura',3,'Pintamos el mural de la olla común','AYC_CREA'),
(7,'Arte y Cultura',4,'Presentamos y comentamos nuestro mural','AYC_APRECIA'),
(7,'Tutoría y Orientación Educativa',1,'Compartimos lo que sentimos cuando ayudamos a otros',NULL),
(7,'Tutoría y Orientación Educativa',2,'Aprendemos a escuchar y respetar turnos',NULL),
(7,'Tutoría y Orientación Educativa',3,'Resolvemos desacuerdos sin pelear',NULL),
(7,'Tutoría y Orientación Educativa',4,'Reconocemos lo que hacemos bien en equipo',NULL),
(7,'Educación Religiosa',1,'Jesús comparte los panes y los peces','ER_ENCUENTRO'),
(7,'Educación Religiosa',2,'Compartimos como hermanos','ER_IDENTIDAD'),
(7,'Educación Religiosa',3,'La solidaridad nos acerca a Dios','ER_ENCUENTRO'),
(7,'Educación Religiosa',4,'Agradecemos por los alimentos de cada día','ER_ENCUENTRO'),
-- Unidad 8: feria de juguetes (dinero, textos para la feria, materiales, fin de año)
(8,'Matemática',1,'¿Cuánto cuesta hacer un juguete?','MAT_CANTIDAD'),
(8,'Matemática',2,'Calculamos el costo de los materiales','MAT_CANTIDAD'),
(8,'Matemática',3,'Fijamos el precio de cada juguete','MAT_CANTIDAD'),
(8,'Matemática',4,'Damos vuelto en la feria','MAT_CANTIDAD'),
(8,'Matemática',5,'¿Cuántos juguetes tenemos que vender?','MAT_CANTIDAD'),
(8,'Matemática',6,'Comparamos precios para no perder','MAT_CANTIDAD'),
(8,'Matemática',7,'Organizamos en una tabla los juguetes que haremos','MAT_DATOS'),
(8,'Matemática',8,'¿Cuánto tiempo atiende cada puesto?','MAT_CANTIDAD'),
(8,'Matemática',9,'La feria: compramos y vendemos','MAT_CANTIDAD'),
(8,'Matemática',10,'Contamos lo que reunimos','MAT_CANTIDAD'),
(8,'Matemática',11,'Representamos en un gráfico lo que vendimos','MAT_DATOS'),
(8,'Comunicación',1,'Conversamos sobre la feria de juguetes','COM_ORAL'),
(8,'Comunicación',2,'Leemos cómo armar un juguete','COM_LEE'),
(8,'Comunicación',3,'Escribimos las instrucciones de nuestro juguete','COM_ESCRIBE'),
(8,'Comunicación',4,'Planificamos el afiche de la feria','COM_ESCRIBE'),
(8,'Comunicación',5,'Escribimos el afiche de la feria','COM_ESCRIBE'),
(8,'Comunicación',6,'Revisamos y corregimos el afiche','COM_ESCRIBE'),
(8,'Comunicación',7,'Leemos los afiches de otros grados','COM_LEE'),
(8,'Comunicación',8,'Escribimos la invitación para las familias','COM_ESCRIBE'),
(8,'Comunicación',9,'Ensayamos cómo ofrecer nuestros juguetes','COM_ORAL'),
(8,'Comunicación',10,'Presentamos nuestros juguetes en la feria','COM_ORAL'),
(8,'Comunicación',11,'Escribimos a las familias cómo nos fue','COM_ESCRIBE'),
(8,'Ciencia y Tecnología',1,'¿Qué material resiste más?','CYT_INDAGA'),
(8,'Ciencia y Tecnología',2,'Clasificamos los materiales que reutilizaremos','CYT_EXPLICA'),
(8,'Ciencia y Tecnología',3,'Diseñamos nuestro juguete con material reciclado','CYT_DISENA'),
(8,'Ciencia y Tecnología',4,'Construimos el prototipo de nuestro juguete','CYT_DISENA'),
(8,'Ciencia y Tecnología',5,'Probamos los juguetes y anotamos qué falla','CYT_DISENA'),
(8,'Ciencia y Tecnología',6,'Mejoramos nuestro juguete para que dure más','CYT_DISENA'),
(8,'Ciencia y Tecnología',7,'Explicamos cómo funciona nuestro juguete','CYT_EXPLICA'),
(8,'Personal Social',1,'¿Qué necesitamos y qué queremos?','PS_ECONOMIA'),
(8,'Personal Social',2,'Nos organizamos en comisiones para la feria','PS_CONVIVE'),
(8,'Personal Social',3,'Hacemos el presupuesto de la feria','PS_ECONOMIA'),
(8,'Personal Social',4,'Reutilizamos materiales para cuidar el ambiente','PS_AMBIENTE'),
(8,'Personal Social',5,'Acordamos normas para atender en la feria','PS_CONVIVE'),
(8,'Personal Social',6,'Usamos con responsabilidad el dinero que reunimos','PS_ECONOMIA'),
(8,'Personal Social',7,'Evaluamos cómo trabajamos en equipo en la feria','PS_CONVIVE'),
(8,'Arte y Cultura',1,'Decoramos nuestros juguetes con colores y formas','AYC_CREA'),
(8,'Arte y Cultura',2,'Elaboramos el letrero de nuestro puesto','AYC_CREA'),
(8,'Arte y Cultura',3,'Apreciamos los juguetes tradicionales del Perú','AYC_APRECIA'),
(8,'Tutoría y Orientación Educativa',1,'Trabajamos en equipo para preparar la feria',NULL),
(8,'Tutoría y Orientación Educativa',2,'Aprendemos a ganar y a perder con respeto',NULL),
(8,'Tutoría y Orientación Educativa',3,'Reconocemos nuestros logros del año',NULL),
(8,'Tutoría y Orientación Educativa',4,'Nos despedimos del año con gratitud',NULL),
(8,'Educación Religiosa',1,'Preparamos nuestro corazón en Adviento','ER_ENCUENTRO'),
(8,'Educación Religiosa',2,'María acepta con alegría el plan de Dios','ER_IDENTIDAD'),
(8,'Educación Religiosa',3,'Compartimos con los demás como Jesús nos enseñó','ER_ENCUENTRO'),
(8,'Educación Religiosa',4,'Celebramos el nacimiento de Jesús en familia','ER_ENCUENTRO');

DO $testeo$
DECLARE
    v_cfg      record;
    v_a        record;     -- 4.º A, la sección de referencia
    v_c        bigint;     -- 4.º C
    v_dominio  text;
    v_hash     text;
    v_rol      smallint;
    v_persona  bigint;
    v_cuenta_c bigint;
    v_sec      record;
    v_plan     bigint;
    v_fuente   record;
    v_exp      bigint;
    v_n        int;
    v_faltan   int;
BEGIN
    SELECT * INTO v_cfg FROM cfg_testeo;

    SELECT s.*, g.codigo AS grado_codigo INTO v_a
      FROM public.secciones s
      JOIN public.grados_educativos g ON g.id = s.grado_id
      JOIN public.anios_escolares ae ON ae.id = s.anio_escolar_id AND ae.anio = 2026
     WHERE g.codigo = 'PRI-04' AND s.nombre = 'A'
     ORDER BY s.id LIMIT 1;
    IF v_a.id IS NULL THEN
        RAISE EXCEPTION 'No existe 4.º A de 2026: corre antes seed.sql y seed_primaria.sql';
    END IF;

    -- 0. La unidad 7 se llamaba «Repartimos en partes iguales»; el título nuevo
    --    resume su situación significativa (olla común, reparto justo).
    UPDATE public.experiencias_aprendizaje
       SET titulo = 'Repartimos de forma justa en la olla común del barrio'
     WHERE titulo = 'Repartimos en partes iguales';

    -- 1. Feriados nacionales que caen en la última unidad
    INSERT INTO public.eventos_calendario (anio_escolar_id, nombre, tipo, fecha_inicio, fecha_fin, descripcion)
    SELECT v_a.anio_escolar_id, x.nombre, 'FERIADO', x.d, x.d, x.fuente
    FROM (VALUES
        ('Feriado: Inmaculada Concepción', DATE '2026-12-08', 'Feriado nacional'),
        ('Feriado: Batalla de Ayacucho',   DATE '2026-12-09', 'Feriado nacional, Ley N.º 31381')
    ) AS x(nombre, d, fuente)
    WHERE NOT EXISTS (SELECT 1 FROM public.eventos_calendario e
                      WHERE e.anio_escolar_id = v_a.anio_escolar_id AND e.nombre = x.nombre);

    -- 2. 4.º C: misma oferta, horario y especialistas que 4.º A, y 25 estudiantes sintéticos
    INSERT INTO public.secciones (anio_escolar_id, institucion_id, grado_id, sede_id, turno_id, nombre, capacidad_maxima, activa)
    VALUES (v_a.anio_escolar_id, v_a.institucion_id, v_a.grado_id, v_a.sede_id, v_a.turno_id, 'C', v_a.capacidad_maxima, true)
    ON CONFLICT (institucion_id, anio_escolar_id, grado_id, nombre) DO UPDATE SET activa = true
    RETURNING id INTO v_c;

    INSERT INTO public.ofertas_curriculares (seccion_id, area_curricular_id, plan_estudio_area_id, activa)
    SELECT v_c, oc.area_curricular_id, oc.plan_estudio_area_id, oc.activa
    FROM public.ofertas_curriculares oc
    WHERE oc.seccion_id = v_a.id
      AND NOT EXISTS (SELECT 1 FROM public.ofertas_curriculares x
                      WHERE x.seccion_id = v_c AND x.area_curricular_id = oc.area_curricular_id);

    INSERT INTO public.horarios_seccion (seccion_id, oferta_curricular_id, dia_semana, hora_inicio, hora_fin, descripcion, vigente_desde, vigente_hasta)
    SELECT v_c, oc_c.id, h.dia_semana, h.hora_inicio, h.hora_fin, h.descripcion, h.vigente_desde, h.vigente_hasta
    FROM public.horarios_seccion h
    JOIN public.ofertas_curriculares oc_a ON oc_a.id = h.oferta_curricular_id
    JOIN public.ofertas_curriculares oc_c ON oc_c.seccion_id = v_c AND oc_c.area_curricular_id = oc_a.area_curricular_id
    WHERE h.seccion_id = v_a.id
      AND NOT EXISTS (SELECT 1 FROM public.horarios_seccion x
                      WHERE x.seccion_id = v_c AND x.dia_semana = h.dia_semana AND x.hora_inicio = h.hora_inicio);

    -- especialistas (Educación Física, Inglés): los mismos de 4.º A
    INSERT INTO public.asignaciones_docentes_areas (oferta_curricular_id, cuenta_usuario_id, vigente_desde)
    SELECT oc_c.id, ada.cuenta_usuario_id, ada.vigente_desde
    FROM public.asignaciones_docentes_areas ada
    JOIN public.ofertas_curriculares oc_a ON oc_a.id = ada.oferta_curricular_id AND oc_a.seccion_id = v_a.id
    JOIN public.ofertas_curriculares oc_c ON oc_c.seccion_id = v_c AND oc_c.area_curricular_id = oc_a.area_curricular_id
    WHERE ada.vigente_hasta IS NULL
      AND ada.cuenta_usuario_id NOT IN (SELECT cuenta_usuario_id FROM public.asignaciones_docentes
                                        WHERE seccion_id = v_a.id AND es_tutor AND vigente_hasta IS NULL)
      AND NOT EXISTS (SELECT 1 FROM public.asignaciones_docentes_areas x
                      WHERE x.oferta_curricular_id = oc_c.id AND x.cuenta_usuario_id = ada.cuenta_usuario_id);

    FOR v_n IN 1..25 LOOP
        DECLARE
            v_codigo text := format('DEMO-%s-C-%s', v_a.grado_codigo, lpad(v_n::text, 3, '0'));
            v_per bigint; v_est bigint; v_mat bigint;
        BEGIN
            INSERT INTO public.personas (nombres, apellidos, tipo_documento, numero_documento)
            VALUES ('Estudiante', v_codigo, 'CODIGO_DEMO', v_codigo)
            ON CONFLICT (tipo_documento, numero_documento) DO UPDATE SET apellidos = excluded.apellidos
            RETURNING id INTO v_per;
            INSERT INTO public.estudiantes (persona_id, codigo_estudiante) VALUES (v_per, v_codigo)
            ON CONFLICT (codigo_estudiante) DO UPDATE SET persona_id = excluded.persona_id
            RETURNING id INTO v_est;
            INSERT INTO public.matriculas (estudiante_id, anio_escolar_id, institucion_id, estado)
            VALUES (v_est, v_a.anio_escolar_id, v_a.institucion_id, 'ACTIVA')
            ON CONFLICT (estudiante_id, anio_escolar_id) DO UPDATE SET estado = 'ACTIVA'
            RETURNING id INTO v_mat;
            INSERT INTO public.ubicaciones_matricula (matricula_id, seccion_id, fecha_inicio, motivo)
            VALUES (v_mat, v_c, DATE '2026-03-16', 'MATRICULA_INICIAL')
            ON CONFLICT (matricula_id, fecha_inicio) DO NOTHING;
        END;
    END LOOP;

    -- 3. Cuentas: la tutora de 4.º A cambia de correo; la de 4.º C se crea.
    --    Mismo dominio y misma contraseña de la demo: aquí no se escribe ninguna.
    SELECT split_part(cu.correo, '@', 2), cu.password_hash INTO v_dominio, v_hash
      FROM public.asignaciones_docentes ad
      JOIN public.cuentas_usuario cu ON cu.id = ad.cuenta_usuario_id
     WHERE ad.seccion_id = v_a.id AND ad.es_tutor AND ad.vigente_hasta IS NULL
     LIMIT 1;

    UPDATE public.cuentas_usuario cu
       SET correo = v_cfg.usuario_a || '@' || v_dominio
      FROM public.asignaciones_docentes ad
     WHERE ad.cuenta_usuario_id = cu.id AND ad.seccion_id = v_a.id AND ad.es_tutor AND ad.vigente_hasta IS NULL
       AND cu.correo <> v_cfg.usuario_a || '@' || v_dominio;

    SELECT id INTO v_rol FROM public.roles WHERE codigo = 'DOCENTE';
    INSERT INTO public.personas (nombres, apellidos, tipo_documento, numero_documento)
    VALUES ('Docente 4.º C', 'Aula', 'CODIGO_DEMO', 'DEMO-DOC-4C')
    ON CONFLICT (tipo_documento, numero_documento) DO UPDATE SET nombres = excluded.nombres
    RETURNING id INTO v_persona;
    INSERT INTO public.cuentas_usuario (persona_id, correo, password_hash, estado)
    VALUES (v_persona, v_cfg.usuario_c || '@' || v_dominio, v_hash, 'ACTIVA')
    ON CONFLICT (persona_id) DO UPDATE SET correo = excluded.correo, estado = 'ACTIVA'
    RETURNING id INTO v_cuenta_c;

    INSERT INTO public.asignaciones_roles (cuenta_usuario_id, rol_id, institucion_id, anio_escolar_id, vigente_desde)
    SELECT v_cuenta_c, v_rol, v_a.institucion_id, v_a.anio_escolar_id, DATE '2026-03-01'
    WHERE NOT EXISTS (SELECT 1 FROM public.asignaciones_roles
                      WHERE cuenta_usuario_id = v_cuenta_c AND rol_id = v_rol AND vigente_hasta IS NULL);

    INSERT INTO public.asignaciones_docentes (cuenta_usuario_id, seccion_id, es_tutor, vigente_desde, funcion)
    SELECT v_cuenta_c, v_c, true, ad.vigente_desde, ad.funcion
    FROM public.asignaciones_docentes ad
    WHERE ad.seccion_id = v_a.id AND ad.es_tutor AND ad.vigente_hasta IS NULL
      AND NOT EXISTS (SELECT 1 FROM public.asignaciones_docentes
                      WHERE seccion_id = v_c AND es_tutor AND vigente_hasta IS NULL)
    LIMIT 1;

    -- la tutora dicta todas las áreas que no tienen especialista
    INSERT INTO public.asignaciones_docentes_areas (oferta_curricular_id, cuenta_usuario_id, vigente_desde)
    SELECT oc.id, v_cuenta_c, DATE '2026-03-16'
    FROM public.ofertas_curriculares oc
    WHERE oc.seccion_id = v_c
      AND NOT EXISTS (SELECT 1 FROM public.asignaciones_docentes_areas x
                      WHERE x.oferta_curricular_id = oc.id AND x.vigente_hasta IS NULL);

    -- 4. Planificación, unidades y sesiones de cada sección de testeo
    FOR v_sec IN
        SELECT s.id AS seccion_id, s.nombre, ad.cuenta_usuario_id AS tutora
          FROM public.secciones s
          JOIN public.asignaciones_docentes ad ON ad.seccion_id = s.id AND ad.es_tutor AND ad.vigente_hasta IS NULL
         WHERE s.id IN (v_a.id, v_c)
    LOOP
        SELECT pa.id INTO v_plan
          FROM public.planificaciones_anuales pa
          JOIN public.destinos_planificacion dp ON dp.planificacion_anual_id = pa.id AND dp.seccion_id = v_sec.seccion_id
         LIMIT 1;
        IF v_plan IS NULL THEN
            INSERT INTO public.planificaciones_anuales (institucion_id, anio_escolar_id, nombre, version, estado, creada_por)
            SELECT pa.institucion_id, pa.anio_escolar_id, 'Planificación anual 4.º ' || v_sec.nombre, pa.version, pa.estado, v_sec.tutora
              FROM public.planificaciones_anuales pa
              JOIN public.experiencias_aprendizaje ea ON ea.planificacion_anual_id = pa.id
             WHERE ea.titulo = 'Hacemos juguetes para la feria del aula'
             LIMIT 1
            RETURNING id INTO v_plan;
            INSERT INTO public.destinos_planificacion (planificacion_anual_id, seccion_id) VALUES (v_plan, v_sec.seccion_id);
        END IF;

        FOR v_fuente IN
            SELECT ea.*, x.u, x.ini, x.fin, x.estado_nuevo
              FROM (VALUES
                    (7::smallint, 'Repartimos de forma justa en la olla común del barrio', DATE '2026-10-26', DATE '2026-11-20', 'FINALIZADA'),
                    (8::smallint, 'Hacemos juguetes para la feria del aula',               DATE '2026-11-23', DATE '2026-12-18', 'EN_CURSO')
                   ) AS x(u, titulo, ini, fin, estado_nuevo)
              JOIN LATERAL (SELECT * FROM public.experiencias_aprendizaje e
                             WHERE e.titulo = x.titulo ORDER BY e.id LIMIT 1) ea ON true
        LOOP
            SELECT id INTO v_exp FROM public.experiencias_aprendizaje
             WHERE planificacion_anual_id = v_plan AND numero_orden = v_fuente.u;
            CONTINUE WHEN v_exp IS NOT NULL;   -- ya existe: no se pisa lo que hizo la docente

            INSERT INTO public.experiencias_aprendizaje
                (planificacion_anual_id, tipo, titulo, situacion_significativa, proposito, fecha_inicio, fecha_fin, numero_orden, estado)
            VALUES (v_plan, v_fuente.tipo, v_fuente.titulo, v_fuente.situacion_significativa, v_fuente.proposito,
                    v_fuente.ini, v_fuente.fin, v_fuente.u, v_fuente.estado_nuevo)
            RETURNING id INTO v_exp;

            -- competencias: las de la unidad de origen más las que usan sus sesiones
            INSERT INTO public.experiencias_competencias (experiencia_id, competencia_id, proposito_especifico)
            SELECT v_exp, ec.competencia_id, ec.proposito_especifico
              FROM public.experiencias_competencias ec WHERE ec.experiencia_id = v_fuente.id;
            INSERT INTO public.experiencias_competencias (experiencia_id, competencia_id)
            SELECT DISTINCT v_exp, c.id
              FROM titulos_testeo t JOIN public.competencias c ON c.codigo = t.comp
             WHERE t.u = v_fuente.u
               AND NOT EXISTS (SELECT 1 FROM public.experiencias_competencias x
                               WHERE x.experiencia_id = v_exp AND x.competencia_id = c.id);

            INSERT INTO public.experiencias_periodos (experiencia_id, periodo_evaluacion_id)
            SELECT v_exp, ep.periodo_evaluacion_id FROM public.experiencias_periodos ep WHERE ep.experiencia_id = v_fuente.id;

            -- criterios e instrumentos, copiados con sus niveles
            INSERT INTO public.criterios_evaluacion (experiencia_id, competencia_id, descripcion, orden)
            SELECT v_exp, ce.competencia_id, ce.descripcion, ce.orden
              FROM public.criterios_evaluacion ce WHERE ce.experiencia_id = v_fuente.id;
            INSERT INTO public.instrumentos_evaluacion (experiencia_id, nombre, tipo, descripcion)
            SELECT v_exp, ie.nombre, ie.tipo, ie.descripcion
              FROM public.instrumentos_evaluacion ie WHERE ie.experiencia_id = v_fuente.id;
            INSERT INTO public.criterios_instrumento (instrumento_id, criterio_id, descripcion, orden)
            SELECT ie_n.id, ce_n.id, ci.descripcion, ci.orden
              FROM public.criterios_instrumento ci
              JOIN public.instrumentos_evaluacion ie ON ie.id = ci.instrumento_id AND ie.experiencia_id = v_fuente.id
              JOIN public.instrumentos_evaluacion ie_n ON ie_n.experiencia_id = v_exp AND ie_n.nombre = ie.nombre
              JOIN public.criterios_evaluacion ce ON ce.id = ci.criterio_id
              JOIN public.criterios_evaluacion ce_n ON ce_n.experiencia_id = v_exp
                   AND ce_n.competencia_id = ce.competencia_id AND ce_n.orden = ce.orden;
            INSERT INTO public.niveles_instrumento (criterio_instrumento_id, codigo, descripcion, orden)
            SELECT ci_n.id, ni.codigo, ni.descripcion, ni.orden
              FROM public.niveles_instrumento ni
              JOIN public.criterios_instrumento ci ON ci.id = ni.criterio_instrumento_id
              JOIN public.instrumentos_evaluacion ie ON ie.id = ci.instrumento_id AND ie.experiencia_id = v_fuente.id
              JOIN public.instrumentos_evaluacion ie_n ON ie_n.experiencia_id = v_exp AND ie_n.nombre = ie.nombre
              JOIN public.criterios_instrumento ci_n ON ci_n.instrumento_id = ie_n.id AND ci_n.orden = ci.orden;

            -- Una sesión por clase de la tutora: la k-ésima clase del área recibe
            -- el k-ésimo título del área. Sin clases en feriados ni gestión.
            CREATE TEMP TABLE IF NOT EXISTS clases_testeo (horario_id bigint, fecha date, ini time, fin time, area text, k int, n int);
            TRUNCATE clases_testeo;
            INSERT INTO clases_testeo
            SELECT h.id, d::date, h.hora_inicio, h.hora_fin, a.nombre,
                   row_number() OVER (PARTITION BY a.nombre ORDER BY d, h.hora_inicio),
                   row_number() OVER (ORDER BY d, h.hora_inicio)
              FROM public.horarios_seccion h
              JOIN public.ofertas_curriculares oc ON oc.id = h.oferta_curricular_id
              JOIN public.areas_curriculares a ON a.id = oc.area_curricular_id
              JOIN public.asignaciones_docentes_areas ada ON ada.oferta_curricular_id = oc.id
                   AND ada.cuenta_usuario_id = v_sec.tutora AND ada.vigente_hasta IS NULL
             CROSS JOIN generate_series(v_fuente.ini, v_fuente.fin, interval '1 day') d
             WHERE h.seccion_id = v_sec.seccion_id
               AND extract(isodow FROM d) = h.dia_semana
               AND h.vigente_hasta IS NULL
               AND NOT EXISTS (SELECT 1 FROM public.eventos_calendario e
                               WHERE e.anio_escolar_id = v_a.anio_escolar_id
                                 AND e.tipo IN ('FERIADO', 'GESTION', 'VACACIONES', 'SUSPENSION')
                                 AND d::date BETWEEN e.fecha_inicio AND e.fecha_fin);

            SELECT count(*) INTO v_faltan FROM clases_testeo c
             WHERE NOT EXISTS (SELECT 1 FROM titulos_testeo t WHERE t.u = v_fuente.u AND t.area = c.area AND t.k = c.k);
            IF v_faltan > 0 THEN
                RAISE EXCEPTION 'Unidad %: % clases sin título en 4.º %', v_fuente.u, v_faltan, v_sec.nombre;
            END IF;

            -- un bloque ya ocupado (por ejemplo, una sesión que la docente movió) no se pisa
            INSERT INTO public.sesiones_planificadas
                (experiencia_id, numero_orden, titulo, duracion_minutos, estado, origen, horario_id, fecha)
            SELECT v_exp, c.n, t.titulo, (extract(epoch FROM c.fin - c.ini) / 60)::smallint,
                   'BORRADOR', 'DOCENTE', c.horario_id, c.fecha
              FROM clases_testeo c
              JOIN titulos_testeo t ON t.u = v_fuente.u AND t.area = c.area AND t.k = c.k
             WHERE NOT EXISTS (SELECT 1 FROM public.sesiones_planificadas sp
                               WHERE sp.horario_id = c.horario_id AND sp.fecha = c.fecha);

            INSERT INTO public.sesiones_competencias (sesion_id, competencia_id)
            SELECT sp.id, co.id
              FROM public.sesiones_planificadas sp
              JOIN clases_testeo c ON c.horario_id = sp.horario_id AND c.fecha = sp.fecha
              JOIN titulos_testeo t ON t.u = v_fuente.u AND t.area = c.area AND t.k = c.k
              JOIN public.competencias co ON co.codigo = t.comp
             WHERE sp.experiencia_id = v_exp
            ON CONFLICT DO NOTHING;

            -- La unidad 7 ya se dictó: cada clase figura como lograda.
            IF v_fuente.u = 7 THEN
                INSERT INTO public.ejecuciones_sesion
                    (sesion_planificada_id, seccion_id, cuenta_docente_id, fecha, hora_inicio, hora_fin, estado, horario_id)
                SELECT sp.id, v_sec.seccion_id, v_sec.tutora, sp.fecha, c.ini, c.fin, 'REALIZADA', sp.horario_id
                  FROM public.sesiones_planificadas sp
                  JOIN clases_testeo c ON c.horario_id = sp.horario_id AND c.fecha = sp.fecha
                 WHERE sp.experiencia_id = v_exp
                ON CONFLICT DO NOTHING;
            END IF;
        END LOOP;
    END LOOP;
END
$testeo$;

COMMIT;
