#!/usr/bin/env bash
# Llena de contenido el escenario de testeo de seed_testeo.sql usando la propia
# app: inicia sesión como cada docente, pide «Preparar las sesiones» de una
# unidad (genera con Gemini, como lo haría ella) y espera a que termine.
# Después marca como aprobado lo que esa docente «ya trabajó».
#
#   4.º A  unidades 7 y 8 generadas y aprobadas (ya preparó todo)
#   4.º C  unidad 7 generada y aprobada; la 8 queda vacía para el testeo
#
# Uso (local):
#   USUARIO_A=nombre.apellido USUARIO_C=otro ./supabase/testeo_preparar.sh
# Contra el VPS y Supabase:
#   API=https://<dominio> PSQL='psql "postgresql://..."' USUARIO_A=... USUARIO_C=... ./supabase/testeo_preparar.sh
#
# La contraseña de las cuentas es la de la demo y se lee de backend/.env.
# Solo genera las sesiones que aún no tienen secuencia: se puede volver a correr.
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
set -a; source "$RAIZ/backend/.env"; set +a
: "${ALLINEDU_DEMO_PASSWORD:?Falta ALLINEDU_DEMO_PASSWORD en backend/.env}"

API="${API:-http://localhost:8091}"
PSQL="${PSQL:-docker exec -i allinedu-reacomodo psql -U postgres}"
DOMINIO="${DOMINIO:-allinedu.test}"
USUARIO_A="${USUARIO_A:-testeo.a}"
USUARIO_C="${USUARIO_C:-testeo.c}"
SOLO="${SOLO:-}"   # p. ej. SOLO=A8 para generar una sola unidad

sql() { $PSQL -v ON_ERROR_STOP=1 -tAq -c "$1"; }

unidad() {   # $1 correo, $2 número de unidad -> id de la unidad
  sql "SELECT ea.id FROM experiencias_aprendizaje ea
         JOIN destinos_planificacion dp ON dp.planificacion_anual_id = ea.planificacion_anual_id
         JOIN asignaciones_docentes ad ON ad.seccion_id = dp.seccion_id AND ad.es_tutor AND ad.vigente_hasta IS NULL
         JOIN cuentas_usuario cu ON cu.id = ad.cuenta_usuario_id
        WHERE cu.correo = '$1' AND ea.numero_orden = $2"
}

generar() {  # $1 correo, $2 número de unidad
  local correo="$1" u="$2" id
  id="$(unidad "$correo" "$u")"
  [[ -n "$id" ]] || { echo "No hay unidad $u para $correo: aplica antes seed_testeo.sql" >&2; exit 1; }
  echo "==> $correo · unidad $u (id $id)"
  API="$API" CORREO="$correo" UNIDAD="$id" python3 -I - <<'PY'
import json, os, sys, time, urllib.request
api, correo, unidad = os.environ['API'], os.environ['CORREO'], os.environ['UNIDAD']
def call(method, path, body=None, token=None):
    req = urllib.request.Request(api + path, method=method,
        data=json.dumps(body).encode() if body is not None else None,
        headers={'Content-Type': 'application/json', **({'Authorization': 'Bearer ' + token} if token else {})})
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.load(r)
token = call('POST', '/api/v1/auth/login', {'email': correo, 'password': os.environ['ALLINEDU_DEMO_PASSWORD']})
token = token.get('token') or token.get('accessToken')
for ronda in (1, 2):                       # la segunda ronda reintenta las que fallaron
    job = call('POST', f'/api/v1/units/{unidad}/drafts', token=token)
    while job.get('running'):
        time.sleep(15)
        job = call('GET', f'/api/v1/units/{unidad}/drafts', token=token)
        print(f"   {job['done']}/{job['total']} listas, {job['failed']} fallidas", flush=True)
    if job.get('pending', 0) == 0:
        break
print(f"   pendientes sin secuencia: {job.get('pending')}")
PY
}

aprobar() {  # $1 correo, $2 número de unidad, $3 cuándo «lo aprobó»
  sql "WITH s AS (
         SELECT sp.id, sp.fecha, cu.id AS cuenta FROM sesiones_planificadas sp
           JOIN experiencias_aprendizaje ea ON ea.id = sp.experiencia_id
           JOIN destinos_planificacion dp ON dp.planificacion_anual_id = ea.planificacion_anual_id
           JOIN asignaciones_docentes ad ON ad.seccion_id = dp.seccion_id AND ad.es_tutor AND ad.vigente_hasta IS NULL
           JOIN cuentas_usuario cu ON cu.id = ad.cuenta_usuario_id
          WHERE cu.correo = '$1' AND ea.numero_orden = $2
            AND EXISTS (SELECT 1 FROM actividades_sesion a WHERE a.sesion_id = sp.id)),
       n AS (UPDATE nudos_sesion nu SET estado = 'ACEPTADO', resuelto_por = s.cuenta, resuelto_at = $3
               FROM s WHERE nu.sesion_id = s.id AND nu.estado = 'PENDIENTE' RETURNING 1)
       UPDATE sesiones_planificadas sp SET estado = 'PUBLICADA', aprobada_por = s.cuenta, aprobada_at = $3
         FROM s WHERE sp.id = s.id AND sp.estado = 'BORRADOR'"
  echo "   aprobadas: $(sql "SELECT count(*) FROM sesiones_planificadas sp JOIN experiencias_aprendizaje ea ON ea.id = sp.experiencia_id
                              JOIN destinos_planificacion dp ON dp.planificacion_anual_id = ea.planificacion_anual_id
                              JOIN asignaciones_docentes ad ON ad.seccion_id = dp.seccion_id AND ad.es_tutor AND ad.vigente_hasta IS NULL
                              JOIN cuentas_usuario cu ON cu.id = ad.cuenta_usuario_id
                             WHERE cu.correo = '$1' AND ea.numero_orden = $2 AND sp.estado = 'PUBLICADA'") de su unidad $2"
}

A="$USUARIO_A@$DOMINIO"
C="$USUARIO_C@$DOMINIO"

# Primero lo que se usa antes: la unidad 8 de 4.º A (testeo del lunes).
[[ -z "$SOLO" || "$SOLO" == A8 ]] && { generar "$A" 8; aprobar "$A" 8 "TIMESTAMPTZ '2026-11-22 19:00-05'"; }
[[ -z "$SOLO" || "$SOLO" == C7 ]] && { generar "$C" 7; aprobar "$C" 7 "(s.fecha - 1) + TIME '20:00'"; }
[[ -z "$SOLO" || "$SOLO" == A7 ]] && { generar "$A" 7; aprobar "$A" 7 "(s.fecha - 1) + TIME '20:00'"; }
echo "Listo. La unidad 8 de $C queda vacía: la prepara ella en el testeo."
