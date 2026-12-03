# Guía de demostración de AllinEdu

La demo muestra el ciclo del docente, la IA que propone y el docente que decide, y la resiliencia del
sistema cuando un servicio satélite se cae. Duración objetivo: 5 minutos.

## Antes de la demo

- Reiniciar solo la base del VPS para que la docente modelo tenga las clases de hoy sin validar. El comando
  está en [PLAN2](PLAN2.md), Paso 15, «Mañana antes de la demo»:

  ```bash
  ssh gabriel@149.34.50.144 'cd /opt/allinedu && docker compose stop backend postgres && docker compose rm -f postgres && docker volume rm allinedu_postgres_data && docker compose up -d'
  ```

  Borra solo el volumen de PostgreSQL; los certificados de Caddy se conservan.
- Probar `https://allinedu.149.34.50.144.nip.io` desde el celular con datos móviles, sin wifi.
- Tener la APK instalada y probada. El APK se envía por WhatsApp; es un build debug.
- Tener el Docker local listo como plan B: `.env` completo y `docker compose --profile mascota up -d`.
- Cerrar programas pesados en la laptop.

Cuentas:

- VPS: `tutor.5a@allinedu.test`. La contraseña de demo está en `ALLINEDU_DEMO_PASSWORD` de
  `/opt/allinedu/.env` del VPS.
- Local: `tutor.5a@allinedu.test` con `demo123` (dato sintético de `.env.example`).

## Guion de 5 minutos

| Tiempo | Acción | Qué decir |
|---|---|---|
| 30 s | Presentar el problema y el producto. | «El docente planifica, aplica y evalúa con varias herramientas sueltas. AllinEdu junta el ciclo completo y deja que la IA proponga; el docente decide.» |
| 30 s | Login en la web del VPS con `tutor.5a@allinedu.test`. | «Entramos con la cuenta de la docente modelo. Este es su escritorio: la semana real, con sus clases y la unidad en curso.» |
| 45 s | Abrir una clase y marcar que no se logró. Revisar la propuesta de reacomodo y aplicarla. | «La clase no se logró. AllinEdu propone cómo correr las siguientes sesiones; nada cambia hasta que la docente revisa y aplica.» |
| 45 s | Entrar a la unidad y preparar el borrador de una sesión con el telar. | «El telar propone la sesión completa en unos 5,6 s. Llega como borrador, con nudos para revisar; la docente aprueba o corrige.» |
| 45 s | Abrir a Titus y preguntarle algo de la pantalla, por ejemplo «¿Cómo uso esta pantalla?». | «Titus conoce el contexto de la pantalla, pero no recibe nombres ni datos de estudiantes. Responde en 0,8 a 2,5 s y aconseja; no cambia nada por su cuenta.» |
| 35 s | En otra terminal: `ssh gabriel@149.34.50.144 "cd /opt/allinedu && docker compose stop mascota"`. Volver a la web y luego `docker compose start mascota`. | «Apagamos solo la mascota. Titus descansa con un 503 amable y todo lo demás sigue funcionando: la clase, el telar y la asistencia. Esto es la resiliencia diseñada.» |
| 55 s | En el celular: abrir la APK, hacer el pase de lista nativo y entrar a Planificación. | «El pase de lista es nativo y rápido. Planificación abre la misma web dentro de la app, con la misma sesión: no hay que volver a entrar.» |
| 15 s | Mostrar en la web el pase de lista hecho desde la APK. Cerrar con la arquitectura en una frase. | «Monolito modular hexagonal con dos satélites: la mascota en Go y el gateway de IA. Los laboratorios están mapeados en el README.» |

En el cierre se puede mostrar la tabla «Lab → dónde está» del [README](../README.md) y el recorrido de un
mensaje a Titus de [ARQUITECTURA](ARQUITECTURA.md).

## Plan B

- **Sin internet o con el VPS caído:** levantar todo en la laptop con
  `docker compose --profile mascota up -d` y abrir `http://localhost:8000`. La contraseña local es `demo123`.
  La primera vez, agregar `--build` y completar `JWT_SECRET` en `.env`.
- **Gemini o el `llm-gateway` caídos:** no ocultarlo; mostrar que es la resiliencia diseñada. El telar avisa
  que la generación no está disponible y Titus responde que está descansando, mientras el resto de la app
  sigue funcionando.
- **La APK falla:** abrir la web del VPS desde el navegador del celular. El pase de lista también está en la
  web.

## Preguntas probables del jurado

| Pregunta | Respuesta breve |
|---|---|
| ¿Por qué no microservicios? | Porque el equipo y el dominio no lo piden: un solo core modular evita contratos, latencia y operación extra. Los satélites se usan solo donde el límite es real: la IA y la mascota. La separación interna ya existe y se verifica con ArchUnit. |
| ¿Por qué Go para la mascota? | Es un servicio sin base de datos y sin reglas de negocio: solo HTTP, memoria y una personalidad. Con la biblioteca estándar pesa 22,4 MB y usa unos 4 MB de RAM, frente a 538 MB del gateway. Es el Lab 13 aplicado. |
| ¿Qué pasa si se cae Gemini? | El `llm-gateway` responde 503 y el core lo traduce a un mensaje amable. El telar avisa, Titus descansa y el resto del sistema sigue; con la mascota apagada el core responde en unos 0,01 s. |
| ¿Cómo protegen los datos de menores? | La mascota y el gateway solo reciben la descripción fija de la pantalla, el primer nombre del docente y el mensaje. No viajan nombres de estudiantes, notas, asistencia ni ids de secciones. La regla está en `AssistantService` y tiene su test. Lo que propone el telar se guarda como borrador sin aprobar: solo la docente lo aprueba. |
| ¿Por qué la app es híbrida? | El pase de lista es lo que el docente usa de pie en el aula y merece una pantalla nativa. El resto de la web ya existe y se reutiliza en un WebView con la misma sesión, sin duplicar veinte pantallas. La app nativa offline-first es roadmap. |
| ¿Cómo crea el docente una unidad nueva? | Hoy no se crea desde la web: unidades, secciones y horarios entran por las semillas y migraciones. La docente puede editar y aprobar sesiones, preparar la unidad con el telar y revisar el documento. La creación de unidades desde la interfaz está en el roadmap. |
| ¿Cómo escalaría a familia y dirección? | Reutilizando el mismo core y la misma base, no un servicio por rol: los datos son compartidos. Se agregan módulos y portales para familia y dirección; los reportes del director pueden ser un satélite MVC como propone el Lab 13. |
| ¿Qué harían distinto? | Reemplazar las lecturas cruzadas por SQL entre módulos por puertos o HTTP, permitir más de un rol por token, agregar la creación de unidades y mover el historial de la mascota a Redis. Spring Modulith y la app offline-first son los siguientes pasos. |

Las deudas completas están en [ARQUITECTURA](ARQUITECTURA.md), sección 7.
