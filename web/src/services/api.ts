// Capa de servicios: la única que habla con el backend (HTTP + JSON)

import type { View } from '../App'

const BASE = '/api/v1'

// Evento que avisa a la UI (App.tsx) que la sesión dejó de ser válida.
// La capa de servicios no manipula el DOM: solo notifica.
export const SESSION_EXPIRED_EVENT = 'allinedu:session-expired'

// El backend no respondió (servidor apagado, sin red, CORS...). Se distingue
// de un 401 para que la UI no confunda un problema de red con credenciales.
export class NetworkError extends Error {
  constructor() {
    super('Sin conexión con el servidor')
    this.name = 'NetworkError'
  }
}

// La mascota está descansando (503). La UI lo distingue para no mostrarlo como un error rojo.
export class AssistantUnavailableError extends Error {
  constructor(message: string) {
    super(message)
    this.name = 'AssistantUnavailableError'
  }
}

function getToken(): string | null {
  return localStorage.getItem('allinedu_token')
}

function authHeaders(): Record<string, string> {
  return { Authorization: `Bearer ${getToken()}` }
}

// Si el backend responde 401 (token vencido o inválido), la sesión ya no sirve:
// se limpia y se notifica para que la UI vuelva al login.
function handleUnauthorized(res: Response): void {
  if (res.status === 401) {
    logout()
    window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT))
  }
}

export interface LoginResponse {
  token: string
  userId: number
  name: string
  email: string
  role: string
  roleScope?: string | null
  educationLevelId?: number | null
  supervisorUserId?: number | null
}

export interface Section {
  id: number
  nombre: string
  grado: string
  descripcion: string
}

// Lo que la docente validó de una clase: se logró, o no se logró y la sesión se aplazó.
export type ClassOutcome = 'LOGRADA' | 'APLAZADA'

export interface WeekBlock {
  slotId: number
  dayOfWeek: number
  date: string
  start: string
  end: string
  area: string
  mine: boolean
  // number: el de la sesión entre las de su curso en la unidad; total: cuántas tiene ese curso
  // («4/7»). Ambos son nulos si la sesión no pertenece a una unidad.
  session: {
    id: number
    unitId: number
    number: number | null
    total: number | null
    title: string
    approved: boolean
    activities: number
  } | null
  // Para una clase todavía sin sesión: la que le toca en el orden de su curso. total son las sesiones
  // previstas para el curso en la unidad. Si la sesión solo está prevista y aún no se redactó,
  // sessionId y title son nulos. Solo de hoy en adelante; no asigna nada.
  suggestion: { sessionId: number | null; number: number; total: number; title: string | null } | null
  // Lo que la docente validó de la clase: LOGRADA o APLAZADA (nulo si todavía no). Si fue APLAZADA, la
  // sesión ya no está en la clase y postponed es la sesión que se aplazó.
  outcome: ClassOutcome | null
  postponed: WeekBlock['session']
  // Si la sesión de esta clase llegó aquí porque no se logró en otra, la fecha de esa clase
  postponedFrom: string | null
}

export interface SlotOptions {
  slotId: number
  date: string
  area: string
  start: string
  end: string
  unitId: number | null
  unitTitle: string | null
  existingSessionId: number | null
  candidates: UnitDetail['sessions']
}

export interface LearningUnit {
  id: number
  // Su número en la planificación del año: «Unidad 8»
  number: number
  title: string
  situation: string | null
  startDate: string
  endDate: string
  approvedSessions: number
  totalSessions: number
}

export interface Week {
  sectionId: number
  weekStart: string
  today: string
  blocks: WeekBlock[]
  unit: LearningUnit | null
}

export interface UnitDetail {
  id: number
  title: string
  situation: string | null
  purpose: string | null
  startDate: string | null
  endDate: string | null
  competencies: { id: number; name: string; purpose: string | null; sessions: number }[]
  sessions: {
    id: number
    number: number
    title: string
    purpose: string | null
    approved: boolean
    competencies: string[]
    activities: number
    openKnots: number
  }[]
}

// La unidad como documento (UC-27): lo que se aprende y cómo se evalúa, área por área.
export interface UnitDocumentCompetency {
  id: number
  name: string
  purpose: string | null
  standard: string | null
  capacities: string[]
  // Vacío si los desempeños del grado todavía no se cargaron del Programa Curricular.
  performances: string[]
  criteria: string[]
  evidence: string | null
  instruments: { name: string; type: string }[]
}

export interface UnitDocument {
  id: number
  title: string
  startDate: string | null
  endDate: string | null
  info: {
    ugel: string | null
    institution: string
    level: string | null
    grade: string | null
    sections: string[]
    directors: string[]
    subdirectors: string[]
    teachers: string[]
  }
  situation: string | null
  guidingQuestion: string | null
  purpose: string | null
  approaches: { name: string; values: string[]; attitudes: string[] }[]
  // name es null para las competencias que no son de un área (las transversales).
  areas: { name: string | null; competencies: UnitDocumentCompetency[] }[]
}

export interface SessionDetail {
  id: number
  unitId: number
  unitTitle: string
  number: number
  title: string
  purpose: string | null
  durationMinutes: number | null
  approved: boolean
  generated: boolean
  editedAt: string | null
  approvedAt: string | null
  competencies: string[]
  criteria: string[]
  evidences: { description: string; format: string | null }[]
  instrument: {
    name: string
    type: string
    criteria: { description: string; levels: { code: string; description: string }[] }[]
  } | null
  dua: { title: string; text: string | null; generated: boolean }[]
  approaches: { title: string; text: string | null }[]
  materials: { name: string; quantity: number | null; required: boolean; description: string | null; generated: boolean }[]
  activities: SessionActivity[]
  // false si el docente ya escribió parte de la sesión: entonces no se pide otro borrador
  regenerable: boolean
  knots: Knot[]
}

// Nudo: algo del borrador que necesita la mirada del docente (ver USE_CASES.md UC-04)
export type KnotType = 'MINUTOS' | 'PASOS' | 'CRITERIOS' | 'MATERIAL' | 'SUPUESTO'
export type KnotState = 'PENDIENTE' | 'ACEPTADO' | 'CAMBIO'

export interface Knot {
  id: number
  type: KnotType
  question: string
  fragment: string | null
  state: KnotState
  answer: string | null
}

// Cómo va la preparación de la unidad en lote
export interface DraftJob {
  running: boolean
  total: number
  done: number
  failed: number
  currentSessionId: number | null
  pending: number
}

export type Moment = 'INICIO' | 'DESARROLLO' | 'CIERRE' | 'OTRO'

export interface SessionActivity {
  id: number
  order: number
  moment: Moment | null
  title: string | null
  instructions: string
  minutes: number | null
  generated: boolean
}

export interface SessionUpdate {
  title: string
  purpose: string
  durationMinutes: number | null
  evidence: string
  activities: { id: number | null; moment: Moment; title: string; instructions: string; minutes: number | null }[]
}

export type Level = 'AD' | 'A' | 'B' | 'C'

export interface ClosureMark {
  competencyId: number
  level: Level
  previousLevel: Level | null
  conclusion: string | null
  recommendation: string | null
  missingConclusion: boolean
}

export interface Closure {
  periodId: number
  periodName: string
  startDate: string
  endDate: string
  competencies: { id: number; name: string }[]
  students: { enrollmentId: number; name: string; code: string; marks: ClosureMark[] }[]
  pendingConclusions: number
}

export interface MarkInput {
  enrollmentId: number
  competencyId: number
  level: Level
  conclusion: string
  recommendation: string
}

export interface Student {
  id: number
  name: string
  code: string
}

// TARDANZA cuenta como presente en los resúmenes, pero se registra aparte.
export type AttendanceStatus = 'PRESENTE' | 'AUSENTE' | 'TARDANZA'

export interface AttendanceEntry {
  studentId: number
  status: AttendanceStatus
}

export interface AttendanceRecord {
  studentId: number
  studentName: string
  date: string
  present: boolean
  status: AttendanceStatus
}

export async function login(email: string, password: string): Promise<LoginResponse> {
  let res: Response
  try {
    res = await fetch(`${BASE}/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, password }),
    })
  } catch {
    throw new NetworkError()
  }
  // Solo un 401 significa credenciales inválidas; un 5xx (o el proxy si el
  // backend está caído) es un problema de servidor, no de credenciales.
  if (res.status === 401) throw new Error('Credenciales inválidas')
  if (!res.ok) throw new NetworkError()
  const data = (await res.json()) as LoginResponse
  localStorage.setItem('allinedu_token', data.token)
  localStorage.setItem('allinedu_name', data.name)
  return data
}

export function logout(): void {
  localStorage.removeItem('allinedu_token')
  localStorage.removeItem('allinedu_name')
}

export function loggedName(): string {
  return localStorage.getItem('allinedu_name') ?? ''
}

export async function getMySections(): Promise<Section[]> {
  const res = await fetch(`${BASE}/sections/me`, { headers: authHeaders() })
  handleUnauthorized(res)
  if (!res.ok) throw new Error('Error al cargar secciones')
  return res.json()
}

export async function getWeek(sectionId: number, date?: string): Promise<Week> {
  const query = date ? `?date=${date}` : ''
  const res = await fetch(`${BASE}/sections/${sectionId}/week${query}`, { headers: authHeaders() })
  handleUnauthorized(res)
  if (!res.ok) throw new Error('Error al cargar el horario')
  return res.json()
}

async function authGet<T>(path: string, what: string): Promise<T> {
  const res = await fetch(`${BASE}${path}`, { headers: authHeaders() })
  handleUnauthorized(res)
  if (!res.ok) throw new Error(`Error al cargar ${what}`)
  return res.json()
}

export function getUnit(unitId: number): Promise<UnitDetail> {
  return authGet(`/units/${unitId}`, 'la unidad')
}

export function getUnitDocument(unitId: number): Promise<UnitDocument> {
  return authGet(`/units/${unitId}/document`, 'el documento de la unidad')
}

export function getSession(sessionId: number): Promise<SessionDetail> {
  return authGet(`/sessions/${sessionId}`, 'la sesión')
}

export async function updateSession(sessionId: number, body: SessionUpdate): Promise<SessionDetail> {
  const res = await fetch(`${BASE}/sessions/${sessionId}`, {
    method: 'PUT',
    headers: { ...authHeaders(), 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  handleUnauthorized(res)
  if (!res.ok) {
    const err = await res.json().catch(() => null)
    throw new Error(err?.message ?? 'No se pudo guardar la sesión')
  }
  return res.json()
}

async function authSend<T>(method: string, path: string, body: unknown, fallback: string): Promise<T> {
  const res = await fetch(`${BASE}${path}`, {
    method,
    headers: { ...authHeaders(), 'Content-Type': 'application/json' },
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  handleUnauthorized(res)
  if (!res.ok) {
    const err = await res.json().catch(() => null)
    throw new Error(err?.message ?? fallback)
  }
  return res.json()
}

// La generación tarda unos segundos; el backend responde 503 si el modelo está ocupado.
// indications: lo que el docente quiere distinto; sus respuestas "Cámbialo" ya van solas.
export function generateDraft(sessionId: number, indications?: string): Promise<SessionDetail> {
  return authSend('POST', `/sessions/${sessionId}/draft`, { indications: indications ?? null }, 'No se pudo preparar el borrador')
}

export function answerKnot(
  sessionId: number,
  knotId: number,
  answer: 'ACEPTADO' | 'CAMBIO',
  text: string,
  remember: boolean,
): Promise<SessionDetail> {
  return authSend('PUT', `/sessions/${sessionId}/knots/${knotId}`, { answer, text, remember }, 'No se pudo guardar tu respuesta')
}

// Prepara en segundo plano todas las sesiones de la unidad que no tienen secuencia.
export function prepareUnit(unitId: number): Promise<DraftJob> {
  return authSend('POST', `/units/${unitId}/drafts`, undefined, 'No se pudo empezar a preparar la unidad')
}

export function getUnitJob(unitId: number): Promise<DraftJob> {
  return authGet(`/units/${unitId}/drafts`, 'el avance de la unidad')
}

// "Mi aula": lo que el docente cuenta de su comunidad y sus materiales, para todos sus borradores.
export async function getClassroom(): Promise<string> {
  const data = await authGet<{ text: string }>('/me/classroom', 'tu aula')
  return data.text
}

export async function saveClassroom(text: string): Promise<string> {
  const data = await authSend<{ text: string }>('PUT', '/me/classroom', { text }, 'No se pudo guardar')
  return data.text
}

export function getSlotOptions(sectionId: number, slotId: number, date: string): Promise<SlotOptions> {
  return authGet(`/sections/${sectionId}/slots/${slotId}?date=${date}`, 'la clase')
}

// sessionId null: crear una sesión nueva para ese bloque y esa fecha.
export async function prepareSlot(
  sectionId: number,
  slotId: number,
  date: string,
  sessionId: number | null,
): Promise<SessionDetail> {
  const res = await fetch(`${BASE}/sections/${sectionId}/slots/${slotId}/session`, {
    method: 'POST',
    headers: { ...authHeaders(), 'Content-Type': 'application/json' },
    body: JSON.stringify({ date, sessionId }),
  })
  handleUnauthorized(res)
  if (!res.ok) {
    const err = await res.json().catch(() => null)
    throw new Error(err?.message ?? 'No se pudo preparar la clase')
  }
  return res.json()
}

// Validar una clase (UC-26): «Sí, se logró» la marca como lograda. Para «no se logró» se aplaza con el
// reacomodo de abajo, que deja la clase como aplazada.
export function markAchieved(sectionId: number, slotId: number, date: string): Promise<{ outcome: ClassOutcome | null }> {
  return authSend('POST', `/sections/${sectionId}/slots/${slotId}/achieved`, { date }, 'No se pudo validar la clase')
}

export function clearAchieved(sectionId: number, slotId: number, date: string): Promise<{ outcome: ClassOutcome | null }> {
  return authSend('DELETE', `/sections/${sectionId}/slots/${slotId}/achieved?date=${date}`, undefined, 'No se pudo deshacer')
}

// Reacomodo (UC-24): el sistema propone cómo correr las sesiones; nada cambia hasta que
// el docente aplica. NO_SE_LOGRO: la clase se dictó y no avanzó. ACTIVIDAD: algo ocupó su hora.
export type RescheduleReason = 'NO_SE_LOGRO' | 'ACTIVIDAD'

export interface RescheduleInput {
  slotId: number
  date: string
  reason: RescheduleReason
  wholeDay: boolean
  activity: string | null
  leaveOut: number[]
}

export interface ClassRef {
  slotId: number
  date: string
  start: string
}

export interface RescheduleItem {
  sessionId: number
  title: string
  area: string
  approved: boolean
  from: ClassRef
  to: ClassRef | null
  outcome: 'SE_CORRE' | 'NO_CABE' | 'SIN_FECHA'
}

export interface RescheduleProposal {
  unitId: number
  unitTitle: string
  unitEnd: string
  items: RescheduleItem[]
  overflow: number
}

export function proposeReschedule(sectionId: number, input: RescheduleInput): Promise<RescheduleProposal> {
  return authSend('POST', `/sections/${sectionId}/reschedules/proposal`, input, 'No se pudo calcular la propuesta')
}

// shownAt: cuándo vio la propuesta, para medir cuánto tarda en decidir.
export function decideReschedule(
  sectionId: number,
  input: RescheduleInput,
  apply: boolean,
  shownAt: string,
): Promise<RescheduleProposal> {
  return authSend(
    'POST',
    `/sections/${sectionId}/reschedules`,
    { proposal: input, apply, shownAt },
    apply ? 'No se pudo aplicar el reacomodo' : 'No se pudo descartar la propuesta',
  )
}

export async function approveSession(sessionId: number): Promise<SessionDetail> {
  const res = await fetch(`${BASE}/sessions/${sessionId}/approval`, { method: 'POST', headers: authHeaders() })
  handleUnauthorized(res)
  if (!res.ok) throw new Error('No se pudo aprobar la sesión')
  return res.json()
}

export function getClosure(sectionId: number): Promise<Closure> {
  return authGet(`/sections/${sectionId}/closure`, 'el cierre del bimestre')
}

// El backend explica en `message` qué regla no se cumplió; se muestra tal cual.
export async function saveMark(sectionId: number, mark: MarkInput): Promise<Closure> {
  const res = await fetch(`${BASE}/sections/${sectionId}/closure/marks`, {
    method: 'PUT',
    headers: { ...authHeaders(), 'Content-Type': 'application/json' },
    body: JSON.stringify(mark),
  })
  handleUnauthorized(res)
  if (!res.ok) {
    const body = await res.json().catch(() => null)
    throw new Error(body?.message ?? 'No se pudo guardar')
  }
  return res.json()
}

export async function getSectionStudents(sectionId: number): Promise<Student[]> {
  const res = await fetch(`${BASE}/sections/${sectionId}/students`, { headers: authHeaders() })
  handleUnauthorized(res)
  if (!res.ok) throw new Error('Error al cargar alumnos')
  return res.json()
}

export async function saveAttendance(
  sectionId: number,
  date: string,
  attendance: AttendanceEntry[],
): Promise<AttendanceRecord[]> {
  const res = await fetch(`${BASE}/sections/${sectionId}/attendance`, {
    method: 'POST',
    headers: { ...authHeaders(), 'Content-Type': 'application/json' },
    body: JSON.stringify({ date, attendance }),
  })
  handleUnauthorized(res)
  if (!res.ok) throw new Error('Error al guardar asistencia')
  return res.json()
}

export async function getAttendance(sectionId: number, date: string): Promise<AttendanceRecord[]> {
  const res = await fetch(`${BASE}/sections/${sectionId}/attendance?date=${date}`, {
    headers: authHeaders(),
  })
  handleUnauthorized(res)
  if (!res.ok) throw new Error('Error al consultar asistencia')
  return res.json()
}

// Chat con Titus. No usa authSend porque el 503 significa "descansa" y la UI lo trata distinto.
export async function assistantMessage(message: string, screen: View['kind']): Promise<string> {
  const res = await fetch(`${BASE}/assistant/messages`, {
    method: 'POST',
    headers: { ...authHeaders(), 'Content-Type': 'application/json' },
    body: JSON.stringify({ message, screen }),
  })
  handleUnauthorized(res)

  if (res.status === 503) {
    const err = await res.json().catch(() => null)
    throw new AssistantUnavailableError(err?.message ?? 'Titus está descansando. Intenta en un momento.')
  }
  if (!res.ok) {
    const err = await res.json().catch(() => null)
    throw new Error(err?.message ?? 'No se pudo hablar con Titus')
  }

  const data = (await res.json()) as { reply: string }
  return data.reply
}

// El backend responde 204 sin cuerpo: no hay JSON que leer.
export async function assistantReset(): Promise<void> {
  const res = await fetch(`${BASE}/assistant/conversation`, {
    method: 'DELETE',
    headers: authHeaders(),
  })
  handleUnauthorized(res)
  if (!res.ok) throw new Error('No se pudo reiniciar la conversación')
}
