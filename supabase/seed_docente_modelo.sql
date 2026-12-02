-- ============================================================================
-- Docente modelo: la tutora de 5.o A (entra como tutor.5a@) con una unidad
-- completa «hasta hoy». Sirve para la demostración y para probar el escritorio,
-- el calendario de la unidad, el reacomodo y la vista de la clase con datos de
-- un uso real de varias semanas.
--
--   · Unidad «Cuidamos el agua de nuestra comunidad», del 09-nov al 04-dic.
--   · Cada clase de sus cursos (MAT, COM, PS, CYT, AYC) tiene su sesión, con
--     competencia, actividades de inicio/desarrollo/cierre y evidencia.
--     Todas aprobadas por la docente (Regla 0a: la IA propone, la docente aprueba).
--   · Las clases anteriores a hoy (hora de Lima) quedan validadas como logradas.
--   · Tres clases no se lograron (una de MAT, COM y CYT). Para cada una queda el
--     reacomodo aplicado, como si la docente lo hubiera hecho desde la app: la
--     sesión pasa a la clase siguiente del curso y las demás se corren (empuje
--     hacia adelante). La clase fallida queda como APLAZADA (REPROGRAMADA).
--
-- Datos sintéticos. Se corre DESPUÉS de seed.sql y seed_primaria.sql.
-- Se puede correr varias veces: si la unidad ya existe, no toca nada.
-- «Hoy» es el día en que se aplica: aplicada otro día, el corte cambia.
-- ============================================================================

BEGIN;

-- Las sesiones de cada curso, en orden, con la competencia que trabajan.
CREATE TEMP TABLE dm_sesiones (area text, n int, titulo text, competencia text) ON COMMIT DROP;
INSERT INTO dm_sesiones VALUES
    ('MAT', 1, '¿Cuánta agua usamos en casa?', 'MAT_CANTIDAD'),
    ('MAT', 2, 'Litros y mililitros: medimos el agua', 'MAT_CANTIDAD'),
    ('MAT', 3, 'Convertimos litros a mililitros', 'MAT_CANTIDAD'),
    ('MAT', 4, 'Problemas de suma y resta con litros', 'MAT_CANTIDAD'),
    ('MAT', 5, '¿Cuánta agua se pierde por un caño que gotea?', 'MAT_CANTIDAD'),
    ('MAT', 6, 'Multiplicamos para calcular el consumo de una semana', 'MAT_CANTIDAD'),
    ('MAT', 7, 'Registramos el consumo de agua del aula en una tabla', 'MAT_DATOS'),
    ('MAT', 8, 'Elaboramos un gráfico de barras del consumo', 'MAT_DATOS'),
    ('MAT', 9, 'Interpretamos el gráfico: ¿qué día gastamos más?', 'MAT_DATOS'),
    ('MAT', 10, 'Calculamos cuánto ahorramos con nuestras acciones', 'MAT_CANTIDAD'),
    ('MAT', 11, 'Problemas de repaso: la feria del ahorro de agua', 'MAT_CANTIDAD'),
    ('MAT', 12, 'Evaluamos lo aprendido sobre medidas de capacidad', 'MAT_CANTIDAD'),
    ('COM', 1, 'Leemos una infografía sobre el agua en el Perú', 'COM_LEE'),
    ('COM', 2, 'Identificamos la información importante de la infografía', 'COM_LEE'),
    ('COM', 3, 'Leemos una noticia sobre la falta de agua', 'COM_LEE'),
    ('COM', 4, 'Deducimos el propósito de la noticia', 'COM_LEE'),
    ('COM', 5, 'Planificamos un afiche para cuidar el agua', 'COM_ESCRIBE'),
    ('COM', 6, 'Escribimos el primer borrador del afiche', 'COM_ESCRIBE'),
    ('COM', 7, 'Revisamos y corregimos el afiche', 'COM_ESCRIBE'),
    ('COM', 8, 'Leemos una carta formal', 'COM_LEE'),
    ('COM', 9, 'Escribimos una carta a la municipalidad', 'COM_ESCRIBE'),
    ('COM', 10, 'Revisamos la carta con una lista de cotejo', 'COM_ESCRIBE'),
    ('COM', 11, 'Opinamos sobre los textos leídos en la unidad', 'COM_LEE'),
    ('COM', 12, 'Presentamos nuestros afiches a las familias', 'COM_ESCRIBE'),
    ('PS', 1, '¿De dónde viene el agua de nuestra comunidad?', 'PS_AMBIENTE'),
    ('PS', 2, 'Las fuentes de agua del Perú y de nuestra región', 'PS_AMBIENTE'),
    ('PS', 3, '¿Quiénes cuidan el agua en la comunidad?', 'PS_AMBIENTE'),
    ('PS', 4, 'El agua como derecho y como responsabilidad', 'PS_AMBIENTE'),
    ('PS', 5, 'Problemas del agua en nuestro barrio', 'PS_AMBIENTE'),
    ('PS', 6, 'Proponemos acciones para cuidar el agua', 'PS_AMBIENTE'),
    ('PS', 7, 'Elaboramos los compromisos del aula', 'PS_AMBIENTE'),
    ('PS', 8, 'Evaluamos nuestros compromisos', 'PS_AMBIENTE'),
    ('CYT', 1, 'El ciclo del agua en la naturaleza', 'CYT_INDAGA'),
    ('CYT', 2, '¿El agua limpia y el agua sucia se ven igual?', 'CYT_INDAGA'),
    ('CYT', 3, 'Formulamos preguntas e hipótesis sobre el filtrado', 'CYT_INDAGA'),
    ('CYT', 4, 'Diseñamos un filtro casero', 'CYT_INDAGA'),
    ('CYT', 5, 'Construimos y probamos el filtro', 'CYT_INDAGA'),
    ('CYT', 6, 'Registramos los resultados del experimento', 'CYT_INDAGA'),
    ('CYT', 7, 'Comparamos resultados con otros equipos', 'CYT_INDAGA'),
    ('CYT', 8, 'Comunicamos nuestras conclusiones', 'CYT_INDAGA'),
    ('AYC', 1, 'Observamos murales sobre la naturaleza', 'AYC_CREA'),
    ('AYC', 2, 'Bocetamos nuestro mural del agua', 'AYC_CREA'),
    ('AYC', 3, 'Pintamos el mural en equipos', 'AYC_CREA'),
    ('AYC', 4, 'Presentamos el mural a la escuela', 'AYC_CREA');

-- Las clases que no se lograron: el número de clase del curso en la unidad
-- (1 = la primera clase de ese curso). Solo cuentan si ya pasaron.
CREATE TEMP TABLE dm_fallas (area text, clase int) ON COMMIT DROP;
INSERT INTO dm_fallas VALUES ('MAT', 5), ('COM', 7), ('CYT', 4);

-- Tablas de trabajo que llena el bloque de abajo.
CREATE TEMP TABLE dm_clases (area text, horario_id bigint, fecha date, hora_inicio time, hora_fin time, idx int) ON COMMIT DROP;
CREATE TEMP TABLE dm_plan (area text, n int, clase_inicial int, clase_final int) ON COMMIT DROP;
CREATE TEMP TABLE dm_movs (area text, falla int, n int, desde int, hasta int) ON COMMIT DROP;
CREATE TEMP TABLE dm_aplazadas (area text, falla int, n int) ON COMMIT DROP;

DO $$
DECLARE
    v_inicio CONSTANT date := DATE '2026-11-09';
    v_fin    CONSTANT date := DATE '2026-12-04';
    v_hoy    CONSTANT date := (now() AT TIME ZONE 'America/Lima')::date;
    v_titulo CONSTANT text := 'Cuidamos el agua de nuestra comunidad';
    v_sec bigint; v_anio bigint; v_inst bigint; v_grado smallint; v_tutora bigint;
    v_plan bigint; v_unidad bigint; v_bim bigint; v_reac bigint;
    v_area text; v_clases int; v_sesiones int; v_falla int; v_k int; v_j int;
    pos int[];
    f record;
BEGIN
    -- 1. Contexto: 5.o A de primaria y su tutora.
    SELECT s.id, s.anio_escolar_id, s.institucion_id, s.grado_id
      INTO v_sec, v_anio, v_inst, v_grado
      FROM public.secciones s
      JOIN public.grados_educativos g ON g.id = s.grado_id
     WHERE g.numero = 5 AND s.nombre = 'A' AND s.activa
       AND g.nivel_id = (SELECT id FROM public.niveles_educativos WHERE codigo = 'PRIMARIA')
     ORDER BY s.id LIMIT 1;
    IF v_sec IS NULL THEN
        RAISE NOTICE 'No hay 5.o A de primaria: corre antes seed.sql y seed_primaria.sql.';
        RETURN;
    END IF;
    SELECT ad.cuenta_usuario_id INTO v_tutora
      FROM public.asignaciones_docentes ad
     WHERE ad.seccion_id = v_sec AND ad.es_tutor AND ad.vigente_hasta IS NULL
     ORDER BY ad.id LIMIT 1;
    IF v_tutora IS NULL THEN
        RAISE NOTICE '5.o A no tiene tutora vigente: no se crea nada.';
        RETURN;
    END IF;
    SELECT id INTO v_bim FROM public.periodos_evaluacion
     WHERE anio_escolar_id = v_anio AND tipo = 'BIMESTRE' AND numero = 4;

    -- 2. Planificación anual de 5.o A (si todavía no tiene una).
    SELECT pa.id INTO v_plan
      FROM public.planificaciones_anuales pa
      JOIN public.destinos_planificacion dp ON dp.planificacion_anual_id = pa.id
     WHERE pa.anio_escolar_id = v_anio AND dp.seccion_id = v_sec
     ORDER BY pa.id LIMIT 1;
    IF v_plan IS NOT NULL AND EXISTS (SELECT 1 FROM public.experiencias_aprendizaje
                                       WHERE planificacion_anual_id = v_plan AND titulo = v_titulo) THEN
        RAISE NOTICE 'La unidad de la docente modelo ya existe: no se toca nada.';
        RETURN;
    END IF;
    IF v_plan IS NULL THEN
        INSERT INTO public.planificaciones_anuales (institucion_id, anio_escolar_id, nombre, version, estado, creada_por)
        VALUES (v_inst, v_anio, 'Planificación anual 5.º A · 2026', 1, 'PUBLICADA', v_tutora)
        ON CONFLICT (institucion_id, anio_escolar_id, nombre, version) DO NOTHING
        RETURNING id INTO v_plan;
        IF v_plan IS NULL THEN
            SELECT id INTO v_plan FROM public.planificaciones_anuales
             WHERE institucion_id = v_inst AND anio_escolar_id = v_anio
               AND nombre = 'Planificación anual 5.º A · 2026' AND version = 1;
        END IF;
        INSERT INTO public.destinos_planificacion (planificacion_anual_id, grado_id, seccion_id)
        VALUES (v_plan, v_grado, v_sec);
    END IF;

    -- 3. La unidad, sus competencias, periodo y criterios.
    INSERT INTO public.experiencias_aprendizaje
        (planificacion_anual_id, tipo, titulo, situacion_significativa, pregunta_orientadora, proposito,
         fecha_inicio, fecha_fin, numero_orden, estado)
    VALUES (v_plan, 'UNIDAD', v_titulo,
            'En el barrio el agua llega por horas y muchas familias la guardan en baldes y tanques. En el aula notamos que el caño del patio gotea todo el día y que nadie sabe cuánta agua se pierde. ¿Qué podemos hacer, desde la escuela, para usar mejor el agua?',
            '¿Cómo podemos medir, cuidar y ahorrar el agua en la escuela y en la casa?',
            'Medir y comparar el consumo de agua, leer y escribir textos para proponer su cuidado, indagar cómo limpiarla y comprometernos como comunidad a usarla mejor.',
            v_inicio, v_fin,
            COALESCE((SELECT max(numero_orden) FROM public.experiencias_aprendizaje WHERE planificacion_anual_id = v_plan), 6) + 1,
            'EN_CURSO')
    RETURNING id INTO v_unidad;

    IF v_bim IS NOT NULL THEN
        INSERT INTO public.experiencias_periodos (experiencia_id, periodo_evaluacion_id)
        VALUES (v_unidad, v_bim) ON CONFLICT DO NOTHING;
    END IF;

    INSERT INTO public.experiencias_competencias (experiencia_id, competencia_id, proposito_especifico)
    SELECT v_unidad, c.id, x.prop
      FROM (VALUES
        ('MAT_CANTIDAD', 'Resolver problemas con litros y mililitros para calcular cuánta agua usa y ahorra una familia.'),
        ('MAT_DATOS',    'Organizar en tablas y gráficos de barras el consumo de agua del aula e interpretarlos.'),
        ('COM_LEE',      'Leer infografías, noticias y cartas sobre el agua, y deducir su propósito.'),
        ('COM_ESCRIBE',  'Escribir un afiche y una carta para proponer el cuidado del agua.'),
        ('PS_AMBIENTE',  'Reconocer las fuentes de agua de la comunidad y proponer acciones para cuidarlas.'),
        ('CYT_INDAGA',   'Indagar cómo se puede limpiar el agua con un filtro casero.'),
        ('AYC_CREA',     'Crear en equipo un mural sobre el cuidado del agua.')
      ) AS x(codigo, prop)
      JOIN public.competencias c ON c.codigo = x.codigo
    ON CONFLICT DO NOTHING;

    INSERT INTO public.criterios_evaluacion (experiencia_id, competencia_id, descripcion, orden)
    SELECT v_unidad, c.id, x.descripcion, x.orden
      FROM (VALUES
        ('MAT_CANTIDAD', 'Convierte litros a mililitros y viceversa en situaciones de consumo de agua.', 1),
        ('MAT_CANTIDAD', 'Resuelve problemas de suma, resta y multiplicación con cantidades de agua.', 2),
        ('MAT_CANTIDAD', 'Explica con sus palabras el procedimiento que usó.', 3),
        ('MAT_DATOS',    'Registra datos del consumo de agua en una tabla de frecuencias.', 1),
        ('MAT_DATOS',    'Elabora un gráfico de barras con los datos de la tabla.', 2),
        ('MAT_DATOS',    'Interpreta el gráfico y responde preguntas sobre el consumo.', 3),
        ('COM_LEE',      'Identifica información explícita en infografías y noticias.', 1),
        ('COM_LEE',      'Deduce el propósito y el tema del texto.', 2),
        ('COM_LEE',      'Opina sobre el contenido del texto a partir de su experiencia.', 3),
        ('COM_ESCRIBE',  'Adecúa el afiche y la carta a su propósito y destinatario.', 1),
        ('COM_ESCRIBE',  'Organiza sus ideas en párrafos con conectores.', 2),
        ('COM_ESCRIBE',  'Revisa y corrige la ortografía y la puntuación.', 3),
        ('PS_AMBIENTE',  'Describe de dónde viene el agua de su comunidad.', 1),
        ('PS_AMBIENTE',  'Explica problemas del uso del agua en su entorno.', 2),
        ('PS_AMBIENTE',  'Propone acciones concretas para cuidar el agua.', 3),
        ('CYT_INDAGA',   'Formula preguntas e hipótesis sobre el filtrado del agua.', 1),
        ('CYT_INDAGA',   'Registra datos de su experimento en una tabla.', 2),
        ('CYT_INDAGA',   'Comunica sus conclusiones con base en los resultados.', 3),
        ('AYC_CREA',     'Propone ideas y bocetos para el mural.', 1),
        ('AYC_CREA',     'Trabaja en equipo para pintar el mural.', 2),
        ('AYC_CREA',     'Explica el mensaje de su obra.', 3)
      ) AS x(codigo, descripcion, orden)
      JOIN public.competencias c ON c.codigo = x.codigo;

    -- 4. Las clases de la tutora en la unidad, curso por curso. Es la misma regla
    --    que usa el backend (ScheduleJdbcAdapter.findTeacherClasses): bloques que
    --    ella dicta, en su día, sin días no lectivos del calendario.
    INSERT INTO dm_clases (area, horario_id, fecha, hora_inicio, hora_fin, idx)
    SELECT a.codigo, h.id, d.dia::date, h.hora_inicio, h.hora_fin,
           row_number() OVER (PARTITION BY a.codigo ORDER BY d.dia, h.hora_inicio, h.id)::int
      FROM public.horarios_seccion h
      JOIN public.ofertas_curriculares oc ON oc.id = h.oferta_curricular_id
      JOIN public.areas_curriculares a ON a.id = oc.area_curricular_id
      CROSS JOIN generate_series(v_inicio, v_fin, interval '1 day') AS d(dia)
     WHERE h.seccion_id = v_sec
       AND EXTRACT(ISODOW FROM d.dia) = h.dia_semana
       AND h.vigente_desde <= d.dia::date
       AND (h.vigente_hasta IS NULL OR h.vigente_hasta >= d.dia::date)
       AND a.codigo IN (SELECT DISTINCT area FROM dm_sesiones)
       AND EXISTS (SELECT 1 FROM public.asignaciones_docentes_areas ada
                    WHERE ada.oferta_curricular_id = h.oferta_curricular_id
                      AND ada.cuenta_usuario_id = v_tutora AND ada.vigente_hasta IS NULL)
       AND NOT EXISTS (SELECT 1 FROM public.eventos_calendario ev
                        WHERE ev.anio_escolar_id = v_anio
                          AND ev.tipo IN ('GESTION', 'VACACIONES', 'FERIADO', 'SUSPENSION')
                          AND d.dia::date BETWEEN ev.fecha_inicio AND ev.fecha_fin);

    -- 5. Simulación del reacomodo por curso. Al inicio la sesión n va en la clase n
    --    y sobran al final tantas clases como fallas haya. Cada falla (ya pasada)
    --    empuja hacia adelante la sesión de esa clase y todas las que siguen: es lo
    --    que propone Reschedule.propose cuando la docente marca «no se logró».
    FOR v_area IN SELECT DISTINCT area FROM dm_sesiones ORDER BY 1 LOOP
        SELECT count(*) INTO v_clases FROM dm_clases WHERE area = v_area;
        SELECT LEAST(v_clases - (SELECT count(*) FROM dm_fallas fl JOIN dm_clases c ON c.area = fl.area AND c.idx = fl.clase
                                  WHERE fl.area = v_area AND c.fecha < v_hoy),
                     (SELECT count(*) FROM dm_sesiones WHERE area = v_area))
          INTO v_sesiones;
        pos := ARRAY(SELECT generate_series(1, v_sesiones));
        FOR v_falla IN SELECT fl.clase FROM dm_fallas fl JOIN dm_clases c ON c.area = fl.area AND c.idx = fl.clase
                        WHERE fl.area = v_area AND c.fecha < v_hoy ORDER BY fl.clase LOOP
            v_k := array_position(pos, v_falla);
            CONTINUE WHEN v_k IS NULL;
            INSERT INTO dm_aplazadas VALUES (v_area, v_falla, v_k);
            FOR v_j IN v_k .. v_sesiones LOOP
                INSERT INTO dm_movs VALUES (v_area, v_falla, v_j, pos[v_j], pos[v_j] + 1);
                pos[v_j] := pos[v_j] + 1;
            END LOOP;
        END LOOP;
        FOR v_j IN 1 .. v_sesiones LOOP
            INSERT INTO dm_plan VALUES (v_area, v_j, v_j, pos[v_j]);
        END LOOP;
    END LOOP;

    -- 6. Las sesiones, ya en su clase final, aprobadas por la docente la noche
    --    anterior a la clase en que estaban previstas (nunca en el futuro).
    INSERT INTO public.sesiones_planificadas
        (experiencia_id, numero_orden, titulo, proposito, duracion_minutos, estado, origen,
         aprobada_por, aprobada_at, horario_id, fecha)
    SELECT v_unidad,
           row_number() OVER (ORDER BY ci.fecha, ci.hora_inicio, ci.horario_id),
           s.titulo, ec.proposito_especifico,
           (EXTRACT(EPOCH FROM (cf.hora_fin - cf.hora_inicio)) / 60)::int,
           'PUBLICADA', 'GENERADA', v_tutora,
           LEAST(((ci.fecha - 1) + TIME '20:30') AT TIME ZONE 'America/Lima', now() - interval '1 hour'),
           cf.horario_id, cf.fecha
      FROM dm_plan p
      JOIN dm_sesiones s ON s.area = p.area AND s.n = p.n
      JOIN dm_clases ci ON ci.area = p.area AND ci.idx = p.clase_inicial
      JOIN dm_clases cf ON cf.area = p.area AND cf.idx = p.clase_final
      JOIN public.competencias c ON c.codigo = s.competencia
      JOIN public.experiencias_competencias ec ON ec.experiencia_id = v_unidad AND ec.competencia_id = c.id;

    CREATE TEMP TABLE dm_ids ON COMMIT DROP AS
    SELECT p.area, p.n, sp.id AS sesion_id, s.titulo, s.competencia, sp.duracion_minutos
      FROM dm_plan p
      JOIN dm_sesiones s ON s.area = p.area AND s.n = p.n
      JOIN dm_clases cf ON cf.area = p.area AND cf.idx = p.clase_final
      JOIN public.sesiones_planificadas sp
        ON sp.experiencia_id = v_unidad AND sp.horario_id = cf.horario_id AND sp.fecha = cf.fecha;

    INSERT INTO public.sesiones_competencias (sesion_id, competencia_id)
    SELECT i.sesion_id, c.id FROM dm_ids i JOIN public.competencias c ON c.codigo = i.competencia
    ON CONFLICT DO NOTHING;

    -- 7. Secuencia didáctica de cada sesión (inicio, desarrollo y cierre).
    INSERT INTO public.actividades_sesion
        (sesion_id, numero_orden, momento, titulo, instrucciones, duracion_minutos, origen)
    SELECT i.sesion_id, x.orden, x.momento, x.titulo,
           CASE x.momento
             WHEN 'INICIO' THEN 'Saludo y recojo de saberes previos: la docente pregunta qué saben sobre «'
                                || i.titulo || '», comunica el propósito y los criterios de la sesión.'
             WHEN 'DESARROLLO' THEN CASE i.area
                WHEN 'MAT' THEN 'En equipos resuelven situaciones sobre «' || i.titulo || '» con material concreto (jarras, botellas graduadas, tablas) y explican su procedimiento.'
                WHEN 'COM' THEN 'Trabajan «' || i.titulo || '» antes, durante y después de la lectura o la escritura, con la guía de la docente.'
                WHEN 'PS'  THEN 'En grupos dialogan sobre «' || i.titulo || '», usando fotos y testimonios de la comunidad, y registran sus ideas.'
                WHEN 'CYT' THEN 'Siguen los pasos de la indagación para «' || i.titulo || '» y anotan lo que observan en su cuaderno de experiencias.'
                ELSE 'En equipos realizan «' || i.titulo || '» y comparten su avance con el aula.'
             END
             ELSE 'Reflexionan: ¿qué aprendimos hoy?, ¿cómo lo aprendimos?, ¿para qué nos sirve en el cuidado del agua?'
           END,
           CASE x.momento WHEN 'DESARROLLO' THEN GREATEST(i.duracion_minutos - 30, 30) ELSE 15 END,
           'GENERADA'
      FROM dm_ids i
     CROSS JOIN (VALUES (1, 'INICIO', 'Recojo de saberes previos'),
                        (2, 'DESARROLLO', 'Trabajo en equipos'),
                        (3, 'CIERRE', 'Reflexión sobre lo aprendido')) AS x(orden, momento, titulo);

    INSERT INTO public.evidencias_previstas (experiencia_id, sesion_id, descripcion, formato)
    SELECT v_unidad, i.sesion_id,
           CASE i.area
             WHEN 'MAT' THEN 'Ficha resuelta con el procedimiento explicado'
             WHEN 'COM' THEN 'Texto trabajado en clase'
             WHEN 'PS'  THEN 'Participación en el diálogo y organizador de ideas'
             WHEN 'CYT' THEN 'Registro del experimento en el cuaderno'
             ELSE 'Avance del mural'
           END,
           CASE i.area WHEN 'PS' THEN 'ORAL' WHEN 'CYT' THEN 'PRODUCTO' WHEN 'AYC' THEN 'PRODUCTO' ELSE 'ESCRITA' END
      FROM dm_ids i;

    -- 8. Clases ya pasadas: logradas. Las fallidas quedan aplazadas (REPROGRAMADA)
    --    con la sesión que no se logró, que es lo que el horario muestra en rojo.
    INSERT INTO public.ejecuciones_sesion
        (sesion_planificada_id, seccion_id, cuenta_docente_id, fecha, hora_inicio, hora_fin, estado, horario_id)
    SELECT i.sesion_id, v_sec, v_tutora, cf.fecha, cf.hora_inicio, cf.hora_fin, 'REALIZADA', cf.horario_id
      FROM dm_plan p
      JOIN dm_ids i ON i.area = p.area AND i.n = p.n
      JOIN dm_clases cf ON cf.area = p.area AND cf.idx = p.clase_final
     WHERE cf.fecha < v_hoy
    ON CONFLICT DO NOTHING;

    INSERT INTO public.ejecuciones_sesion
        (sesion_planificada_id, seccion_id, cuenta_docente_id, fecha, hora_inicio, hora_fin,
         estado, motivo_cambio, horario_id)
    SELECT i.sesion_id, v_sec, v_tutora, c.fecha, c.hora_inicio, c.hora_fin, 'REPROGRAMADA', 'No se logró', c.horario_id
      FROM dm_aplazadas ap
      JOIN dm_ids i ON i.area = ap.area AND i.n = ap.n
      JOIN dm_clases c ON c.area = ap.area AND c.idx = ap.falla
    ON CONFLICT DO NOTHING;

    -- 9. El reacomodo de cada falla, con sus movimientos, como si se hubiera
    --    aplicado desde la app esa misma tarde.
    FOR f IN SELECT ap.area, ap.falla, c.horario_id, c.fecha
               FROM dm_aplazadas ap JOIN dm_clases c ON c.area = ap.area AND c.idx = ap.falla
              ORDER BY c.fecha LOOP
        INSERT INTO public.reacomodos
            (seccion_id, experiencia_id, horario_id, fecha, motivo, todo_el_dia, actividad,
             decision, sin_cambios, mostrado_at, decidido_por, decidido_at)
        VALUES (v_sec, v_unidad, f.horario_id, f.fecha, 'NO_SE_LOGRO', false, NULL,
                'APLICADO', true,
                (f.fecha + TIME '18:28') AT TIME ZONE 'America/Lima', v_tutora,
                (f.fecha + TIME '18:30') AT TIME ZONE 'America/Lima')
        RETURNING id INTO v_reac;

        INSERT INTO public.reacomodos_movimientos
            (reacomodo_id, sesion_id, horario_antes, fecha_antes, horario_despues, fecha_despues)
        SELECT v_reac, i.sesion_id, ca.horario_id, ca.fecha, cd.horario_id, cd.fecha
          FROM dm_movs m
          JOIN dm_ids i ON i.area = m.area AND i.n = m.n
          JOIN dm_clases ca ON ca.area = m.area AND ca.idx = m.desde
          JOIN dm_clases cd ON cd.area = m.area AND cd.idx = m.hasta
         WHERE m.area = f.area AND m.falla = f.falla;
    END LOOP;

    RAISE NOTICE 'Docente modelo lista: unidad %, % sesiones aprobadas, % clases logradas, % aplazadas (hoy = %).',
        v_unidad,
        (SELECT count(*) FROM dm_ids),
        (SELECT count(*) FROM dm_plan p JOIN dm_clases cf ON cf.area = p.area AND cf.idx = p.clase_final WHERE cf.fecha < v_hoy),
        (SELECT count(*) FROM dm_aplazadas),
        v_hoy;
END $$;

COMMIT;
