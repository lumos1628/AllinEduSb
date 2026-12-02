import { useEffect, useState } from 'react'
import type { CSSProperties } from 'react'
import { getAttendance, getClosure, getMySections, getWeek } from '../services/api'
import type { AttendanceRecord, AttendanceStatus, ClassOutcome, Closure, Section, Week, WeekBlock } from '../services/api'
import type { ClassInfo } from './ClassView'
import Chain from './Chain'
import Tocapu from './Tocapu'
import Icon from './Icon'
import type { IconName } from './Icon'
import Loading from './Loading'
import UnitDocumentDialog from './UnitDocumentDialog'
import { BAND_MOTIFS, threadOf } from './tejido'
import type { Weave } from './tejido'

interface Props {
  userName: string
  onTakeAttendance: (section: Section) => void
  onOpenUnit: (unitId: number, sectionId: number) => void
  onOpenClosure: (section: Section) => void
  onOpenClass: (section: Section, info: ClassInfo, sessionId: number) => void
  onPrepareClass: (section: Section, slotId: number, date: string) => void
}

const DAY_SHORT = ['', 'Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom']

// "2026-10-19" se interpreta en hora local, no en UTC (evita correrse un día).
function parseDate(iso: string): Date {
  const [y, m, d] = iso.split('-').map(Number)
  return new Date(y, m - 1, d)
}

function longDate(iso: string): string {
  return new Intl.DateTimeFormat('es-PE', { weekday: 'long', day: 'numeric', month: 'long' }).format(parseDate(iso))
}


function shortDate(iso: string): string {
  return new Intl.DateTimeFormat('es-PE', { day: 'numeric', month: 'short' }).format(parseDate(iso))
}

// "lunes 23 de nov.": el día de la semana con la fecha corta
function dayLabel(iso: string): string {
  const d = parseDate(iso)
  const weekday = new Intl.DateTimeFormat('es-PE', { weekday: 'long' }).format(d)
  // es-PE abrevia el mes suelto con mayúscula («Nov.»); dentro de la frase va en minúscula
  const month = new Intl.DateTimeFormat('es-PE', { month: 'short' }).format(d).toLowerCase()
  return `${weekday} ${d.getDate()} de ${month}`
}

function isoDate(d: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

function addDays(iso: string, days: number): string {
  const d = parseDate(iso)
  d.setDate(d.getDate() + days)
  return isoDate(d)
}

function minutes(hhmm: string): number {
  const [h, m] = hhmm.split(':').map(Number)
  return h * 60 + m
}

// "4.º de primaria" + "B" → "4.º B"
function sectionLabel(s: Section): string {
  return `${s.grado.trim().split(/\s+/)[0]} ${s.nombre}`
}

function greeting(now: Date): string {
  const h = now.getHours()
  if (h < 12) return 'Buenos días'
  if (h < 19) return 'Buenas tardes'
  return 'Buenas noches'
}

type BlockState = 'past' | 'now' | 'next' | 'later'

function stateOf(block: WeekBlock, nowMin: number, nextStart: string | null): BlockState {
  if (nowMin >= minutes(block.end)) return 'past'
  if (nowMin >= minutes(block.start)) return 'now'
  return block.start === nextStart ? 'next' : 'later'
}

const STATE_LABEL: Record<BlockState, string> = { past: 'Terminó', now: 'Ahora', next: 'Sigue', later: '' }

type Prep = { label: string; tone: 'ready' | 'draft' | 'empty' }

// Lo aprobado está tejido, el borrador solo dibujado y lo que falta es telar vacío.
const WEAVE: Record<Prep['tone'], Weave> = { ready: 'woven', draft: 'drawn', empty: 'bare' }

// Qué tan lista está la sesión de esa clase. Dice lo que existe, no lo inventa.
function prepOf(b: WeekBlock): Prep {
  if (!b.session) return { label: 'Sin preparar', tone: 'empty' }
  if (b.session.activities === 0) return { label: 'Sin secuencia', tone: 'empty' }
  if (!b.session.approved) return { label: 'Borrador por revisar', tone: 'draft' }
  return { label: 'Lista', tone: 'ready' }
}

// Lo que la docente validó de la clase y lo que eso deja en el horario, siempre con texto además del color:
// lograda (verde), no se logró (rojo) y, en la clase a la que pasó su sesión, aplazada (amarillo).
type ResultTone = 'done' | 'postponed' | 'moved'
const OUTCOME: Record<ClassOutcome, { label: string; tone: ResultTone }> = {
  LOGRADA: { label: 'Lograda', tone: 'done' },
  APLAZADA: { label: 'No se logró', tone: 'postponed' },
}

function resultOf(block: WeekBlock): { label: string; tone: ResultTone } | null {
  if (!block.mine) return null
  if (block.outcome) return OUTCOME[block.outcome]
  // La sesión llegó a esta clase porque no se logró en otra: sigue pendiente y va en amarillo
  if (block.session && block.postponedFrom) return { label: 'Aplazada', tone: 'moved' }
  return null
}

// El hilo del área con la textura de su preparación. El texto del estado va al lado.
function AreaKnot({ block, size }: { block: WeekBlock; size: number }) {
  const thread = threadOf(block.area)
  return <Tocapu motif={thread.motif} dye={thread.dye} weave={WEAVE[prepOf(block).tone]} size={size} />
}

interface ClassCardProps {
  block: WeekBlock
  timeState?: BlockState
  onOpen: (block: WeekBlock) => void
}

// "Sesión 4/7 · Matemática": la cuarta de las siete sesiones de ese curso en la unidad. Una clase
// todavía sin sesión dice la que le toca; si ya no quedan sesiones por ubicar, solo el área.
function classTitle(block: WeekBlock): string {
  if (!block.mine) return block.area
  const s = block.session ?? block.postponed ?? block.suggestion
  if (!s?.number) return block.area
  return `Sesión ${s.total ? `${s.number}/${s.total}` : s.number} · ${block.area}`
}

function ClassCard({ block, timeState, onOpen }: ClassCardProps) {
  const prep = prepOf(block)
  const result = resultOf(block)
  const time = timeState && STATE_LABEL[timeState]
  const body = (
    <>
      <span className="class-card-time">{block.start}</span>
      <span className="class-card-knot">{block.mine && <AreaKnot block={block} size={26} />}</span>
      <span className="class-card-text">
        <span className="class-card-area">{classTitle(block)}</span>
        <span className="class-card-sub">
          {!block.mine
            ? 'La dicta otro docente'
            : block.outcome === 'APLAZADA'
              ? `La sesión pasó a otra clase${block.postponed ? `: ${block.postponed.title}` : ''}`
              : block.session
              ? block.postponedFrom
                ? `Viene del ${shortDate(block.postponedFrom)}: ${block.session.title}`
                : block.session.title
              : block.suggestion
                ? block.suggestion.title
                  ? `Le toca: ${block.suggestion.title}`
                  : 'Sesión por definir'
                : 'Todavía no tiene sesión'}
        </span>
      </span>
      <span className="class-card-side">
        {time && <span className={`class-time is-${timeState}`}>{time}</span>}
        {block.mine && (
          <span className={`class-state is-${result ? result.tone : prep.tone}`}>{result ? result.label : prep.label}</span>
        )}
      </span>
    </>
  )
  if (!block.mine) return <div className="class-card is-other">{body}</div>
  // Una clase aplazada ya no tiene sesión: queda como constancia, no se abre ni se vuelve a preparar.
  if (block.outcome === 'APLAZADA') return <div className="class-card is-postponed">{body}</div>
  return (
    <button
      className={`class-card${timeState === 'now' ? ' is-now' : ''}${result ? ` is-${result.tone}` : ''}`}
      onClick={() => onOpen(block)}
      aria-label={`${classTitle(block)}, ${block.start} a ${block.end}: ${result ? result.label : prep.label}. ${block.session ? 'Abrir la clase' : 'Preparar la clase'}`}
    >
      {body}
    </button>
  )
}

interface DayProps {
  title: string
  blocks: WeekBlock[]
  isToday: boolean
  empty: string
  onOpen: (block: WeekBlock) => void
  // La lista todavía está llegando: se muestra su silueta, no el mensaje de vacío
  waiting?: boolean
}

function DayClasses({ title, blocks, isToday, empty, onOpen, waiting = false }: DayProps) {
  const now = new Date()
  const nowMin = now.getHours() * 60 + now.getMinutes()
  const upcoming = blocks.find((b) => minutes(b.start) > nowMin)
  const id = `day-${title.replace(/\W+/g, '-')}`
  const pending = blocks.filter((b) => b.mine && prepOf(b).tone !== 'ready').length
  return (
    <section className="desk-day-block" aria-labelledby={id}>
      <div className="desk-head">
        <h2 id={id} className="home-label desk-day-title">{title}</h2>
        {!isToday && blocks.length > 0 && (
          <span className={pending ? 'class-state is-draft' : 'class-state is-ready'}>
            {pending ? `${pending} por preparar` : 'Todo listo'}
          </span>
        )}
      </div>
      {waiting ? (
        <Loading label="Cargando las próximas clases…" layout="rows" hero={false} />
      ) : blocks.length === 0 ? (
        <p className="home-empty">{empty}</p>
      ) : (
        <ol className="class-list">
          {blocks.map((b) => (
            <li key={`${b.date}-${b.start}`}>
              <ClassCard block={b} timeState={isToday ? stateOf(b, nowMin, upcoming?.start ?? null) : undefined} onOpen={onOpen} />
            </li>
          ))}
        </ol>
      )}
    </section>
  )
}

// La cabeza de cada tarjeta del escritorio: qué abre y la flecha que dice que se abre.
function CardHead({ icon, label }: { icon: IconName; label: string }) {
  return (
    <span className="desk-card-head">
      <Icon name={icon} size={20} />
      <span className="desk-card-label">{label}</span>
      <Icon name="next" size={18} className="desk-card-go" />
    </span>
  )
}

// Sin unidad o sin bimestre abierto, la tarjeta no abre nada: la misma forma, sin botón.
function QuietCard({ icon, label, text }: { icon: IconName; label: string; text: string }) {
  return (
    <div className="desk-card is-quiet">
      <span className="desk-card-head">
        <Icon name={icon} size={20} />
        <span className="desk-card-label">{label}</span>
      </span>
      <span className="desk-card-meta">{text}</span>
    </div>
  )
}

function ClosureCard({ closure, onOpen }: { closure: Closure; onOpen: () => void }) {
  const pending = closure.pendingConclusions
  return (
    <button type="button" className={pending > 0 ? 'desk-card is-pending' : 'desk-card'} onClick={onOpen}>
      <CardHead icon="sheet" label="Registro auxiliar" />
      <span className="desk-card-title">{closure.periodName}</span>
      {pending > 0 ? (
        <span className="desk-card-status">
          <span className="desk-card-num">{pending}</span>
          {pending === 1 ? 'conclusión por escribir' : 'conclusiones por escribir'}
        </span>
      ) : (
        <span className="desk-card-status is-done">
          <Icon name="check" size={20} />
          Todas las conclusiones están escritas
        </span>
      )}
    </button>
  )
}

const STATUS_WORDS: [AttendanceStatus, string, string][] = [
  ['PRESENTE', 'presente', 'presentes'],
  ['TARDANZA', 'tardanza', 'tardanzas'],
  ['AUSENTE', 'falta', 'faltas'],
]

// «23 presentes, 1 tardanza»: solo lo que hubo
function attendanceLine(records: AttendanceRecord[]): string {
  return STATUS_WORDS.map(([status, one, many]) => {
    const n = records.filter((r) => r.status === status).length
    return n ? `${n} ${n === 1 ? one : many}` : ''
  })
    .filter(Boolean)
    .join(', ')
}

interface AttendanceCardProps {
  // undefined mientras llega; null si no se pudo consultar
  records: AttendanceRecord[] | null | undefined
  hasClasses: boolean
  onOpen: () => void
}

// La asistencia de hoy: si ya se tomó, cuántos vinieron; si hay clases y falta, queda marcada.
function AttendanceCard({ records, hasClasses, onOpen }: AttendanceCardProps) {
  const taken = !!records && records.length > 0
  const pending = records !== undefined && !taken && hasClasses
  return (
    <button type="button" className={pending ? 'desk-card is-pending' : 'desk-card'} onClick={onOpen}>
      <CardHead icon="people" label="Asistencia" />
      <span className="desk-card-title">{taken ? 'Asistencia tomada' : 'Tomar asistencia'}</span>
      {taken ? (
        <span className="desk-card-status is-done">
          <Icon name="check" size={20} />
          {attendanceLine(records)}
        </span>
      ) : (
        records !== undefined && (
          <span className="desk-card-status">
            {hasClasses ? 'Todavía no la tomas hoy' : 'Hoy no hay clases en el horario'}
          </span>
        )
      )}
    </button>
  )
}

interface DeskCardsProps {
  week: Week
  // undefined mientras llega; null si la sección no tiene un bimestre abierto
  closure: Closure | null | undefined
  attendance: AttendanceRecord[] | null | undefined
  hasClassesToday: boolean
  onOpenUnit: (unitId: number, sectionId: number) => void
  onOpenClosure: () => void
  onTakeAttendance: () => void
}

// Cuatro tarjetas iguales a la derecha, que entran enteras en la pantalla; cada una es un solo
// botón: la asistencia de hoy, el documento de la unidad (qué se aprende y cómo se evalúa), sus
// semanas (cuándo se dicta cada sesión) y el registro auxiliar del bimestre. Tres líneas cada
// una: qué abre, el título y un dato. Dentro de un botón solo cabe contenido de texto: no llevan
// títulos, todo va en <span>.
function DeskCards({
  week,
  closure,
  attendance,
  hasClassesToday,
  onOpenUnit,
  onOpenClosure,
  onTakeAttendance,
}: DeskCardsProps) {
  const unit = week.unit
  const noUnit = 'Esta sección no tiene una unidad en curso.'
  return (
    <div className="desk-cards">
      <AttendanceCard
        records={attendance}
        hasClasses={hasClassesToday}
        onOpen={onTakeAttendance}
      />

      {unit ? (
        <UnitDocumentDialog unitId={unit.id} className="desk-card">
          <CardHead icon="doc" label="Documento de la unidad" />
          <span className="desk-card-title">{unit.title}</span>
          <span className="desk-card-meta">
            {unit.startDate > week.today
              ? `Empieza el ${longDate(unit.startDate)}`
              : 'Situación, enfoques y evaluación por área'}
          </span>
        </UnitDocumentDialog>
      ) : (
        <QuietCard icon="doc" label="Documento de la unidad" text={noUnit} />
      )}

      {unit ? (
        <button type="button" className="desk-card" onClick={() => onOpenUnit(unit.id, week.sectionId)}>
          <CardHead icon="calendar" label="Semanas de la unidad" />
          <span className="desk-card-title is-dates">
            Del {shortDate(unit.startDate)} al {shortDate(unit.endDate)}
          </span>
          <span className="unit-band" style={{ '--n': unit.totalSessions } as CSSProperties} aria-hidden="true">
            {Array.from({ length: unit.totalSessions }, (_, i) => (
              <Tocapu
                key={i}
                motif={BAND_MOTIFS[i % BAND_MOTIFS.length]}
                dye="maiz"
                weave={i < unit.approvedSessions ? 'woven' : 'drawn'}
                size={22}
              />
            ))}
          </span>
          <span className="desk-card-meta">
            <strong>{unit.approvedSessions}</strong> de {unit.totalSessions} sesiones aprobadas por ti
          </span>
        </button>
      ) : (
        <QuietCard icon="calendar" label="Semanas de la unidad" text={noUnit} />
      )}

      {closure ? (
        <ClosureCard closure={closure} onOpen={onOpenClosure} />
      ) : (
        <QuietCard
          icon="sheet"
          label="Registro auxiliar"
          text={closure === undefined ? 'Cargando el bimestre…' : 'Esta sección no tiene un bimestre abierto.'}
        />
      )}

    </div>
  )
}

// El horario de esta semana. Las demás semanas se ven en «Semanas de la unidad».
function WeekGrid({ week, onOpen }: { week: Week; onOpen: (block: WeekBlock) => void }) {
  const days = [...new Set(week.blocks.map((b) => b.dayOfWeek))].sort()
  const starts = [...new Set(week.blocks.map((b) => b.start))].sort((a, b) => minutes(a) - minutes(b))
  const byKey = new Map(week.blocks.map((b) => [`${b.dayOfWeek}-${b.start}`, b]))
  const dateOf = (d: number) => week.blocks.find((b) => b.dayOfWeek === d)!.date

  return (
    <section className="desk-week" aria-labelledby="desk-week-title">
      <h2 id="desk-week-title" className="home-label">
        Horario de esta semana
      </h2>
      {days.length === 0 ? (
        <p className="home-empty">No hay clases en el horario de esta semana.</p>
      ) : (
      <div className="desk-week-scroll">
        <table className="desk-grid">
          <thead>
            <tr>
              <th scope="col"><span className="sr-only">Hora</span></th>
              {days.map((d) => {
                const isToday = dateOf(d) === week.today
                return (
                  <th key={d} scope="col" className={isToday ? 'is-today' : undefined}>
                    {isToday ? 'Hoy' : DAY_SHORT[d]} {parseDate(dateOf(d)).getDate()}
                  </th>
                )
              })}
            </tr>
          </thead>
          <tbody>
            {starts.map((s) => (
              <tr key={s}>
                <th scope="row">{s}</th>
                {days.map((d) => {
                  const b = byKey.get(`${d}-${s}`)
                  const isToday = dateOf(d) === week.today
                  const isPast = dateOf(d) < week.today
                  const result = b ? resultOf(b) : null
                  const cls = [
                    'desk-cell',
                    isToday && 'is-today',
                    isPast && 'is-past',
                    b && !b.mine && 'is-other',
                    result && `is-${result.tone}`,
                  ]
                    .filter(Boolean)
                    .join(' ')
                  return (
                    <td key={d} className={cls}>
                      {b && !b.mine && (
                        <>
                          <span className="desk-cell-area">{b.area}</span>
                          <span className="desk-cell-sub">otro docente</span>
                        </>
                      )}
                      {b && b.mine && b.outcome === 'APLAZADA' && (
                        <>
                          <span className="desk-cell-area">{b.area}</span>
                          <span className="desk-cell-sub is-postponed">No se logró</span>
                          {b.postponed && <span className="desk-cell-sub">{b.postponed.title}</span>}
                        </>
                      )}
                      {b && b.mine && b.outcome !== 'APLAZADA' && (
                        <button className="desk-cell-btn" onClick={() => onOpen(b)}>
                          <AreaKnot block={b} size={16} />
                          <span className="desk-cell-area">{b.area}</span>
                          <span className={`desk-cell-sub is-${result ? result.tone : prepOf(b).tone}`}>
                            {result ? result.label : prepOf(b).label}
                            {result?.tone === 'moved' && b.postponedFrom ? ` del ${shortDate(b.postponedFrom)}` : ''}
                          </span>
                        </button>
                      )}
                    </td>
                  )
                })}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      )}
    </section>
  )
}

function ChainTrack() {
  return (
    <section className="home-chain" aria-labelledby="home-chain-title">
      <h2 id="home-chain-title" className="home-label">Lo que hace AllinEdu por tu clase</h2>
      <Chain size={32} hints />
    </section>
  )
}

export default function Home({ userName, onTakeAttendance, onOpenUnit, onOpenClosure, onOpenClass, onPrepareClass }: Props) {
  const [sections, setSections] = useState<Section[]>([])
  const [current, setCurrent] = useState<Section | null>(null)
  const [week, setWeek] = useState<Week | null>(null)
  // La semana siguiente solo se pide si hoy ya no quedan días con clases (p. ej. viernes).
  const [nextWeek, setNextWeek] = useState<Week | null>(null)
  const [nextPending, setNextPending] = useState(false)
  // undefined mientras llega; null si la sección no tiene un bimestre abierto
  const [closure, setClosure] = useState<Closure | null | undefined>(undefined)
  // La asistencia de hoy: undefined mientras llega; null si no se pudo consultar
  const [attendance, setAttendance] = useState<AttendanceRecord[] | null | undefined>(undefined)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const now = new Date()

  useEffect(() => {
    getMySections()
      .then((list) => {
        setSections(list)
        setCurrent(list[0] ?? null)
        if (list.length === 0) setLoading(false)
      })
      .catch(() => {
        setError('No se pudieron cargar tus secciones. Revisa tu conexión y vuelve a entrar.')
        setLoading(false)
      })
  }, [])

  useEffect(() => {
    if (!current) return
    let alive = true
    getWeek(current.id)
      .then((w) => {
        if (!alive) return
        setWeek(w)
        getAttendance(current.id, w.today)
          .then((r) => alive && setAttendance(r))
          .catch(() => alive && setAttendance(null))
        const laterThisWeek = w.blocks.some((b) => b.date > w.today)
        if (!laterThisWeek) {
          setNextPending(true)
          getWeek(current.id, addDays(w.weekStart, 7))
            .then((n) => alive && setNextWeek(n))
            .catch(() => alive && setNextWeek(null))
            .finally(() => alive && setNextPending(false))
        }
      })
      .catch(() => alive && setError('No se pudo cargar el horario de la sección. Revisa tu conexión e inténtalo de nuevo.'))
      .finally(() => alive && setLoading(false))
    // El cierre es opcional en el inicio: si no hay bimestre abierto, no se muestra.
    getClosure(current.id)
      .then((c) => alive && setClosure(c))
      .catch(() => alive && setClosure(null))
    return () => {
      alive = false
    }
  }, [current])

  const todayBlocks = week ? week.blocks.filter((b) => b.date === week.today) : []
  const nextDate = week
    ? [...week.blocks, ...(nextWeek?.blocks ?? [])].map((b) => b.date).filter((d) => d > week.today).sort()[0]
    : undefined
  const nextBlocks = nextDate ? [...week!.blocks, ...(nextWeek?.blocks ?? [])].filter((b) => b.date === nextDate) : []

  function openClass(block: WeekBlock) {
    if (!current) return
    const info = {
      slotId: block.slotId,
      date: block.date,
      start: block.start,
      end: block.end,
      area: block.area,
      outcome: block.outcome,
      postponedFrom: block.postponedFrom,
    }
    if (block.session) onOpenClass(current, info, block.session.id)
    else onPrepareClass(current, block.slotId, block.date)
  }


  return (
    <div className="home">
      {/* Arriba, la unidad que se está trabajando: la fecha de hoy va en las sesiones del día */}
      <div className="home-hero">
        <p className="home-greet">{greeting(now)}{userName ? `, ${userName}` : ''}</p>
        {week && (
          <h1 className="home-unit">
            {week.unit ? (
              <>
                <span className="home-unit-num">
                  Unidad {week.unit.number}
                  {week.unit.startDate > week.today && `, empieza el ${dayLabel(week.unit.startDate)}`}
                </span>
                <span className="home-unit-title">{week.unit.title}</span>
              </>
            ) : (
              <span className="home-unit-title">Sin unidad en curso</span>
            )}
          </h1>
        )}
      </div>

      {sections.length > 1 && (
        <div className="desk-tabs" role="tablist" aria-label="Tus secciones">
          {sections.map((s) => (
            <button
              key={s.id}
              role="tab"
              aria-selected={current?.id === s.id}
              className="desk-tab"
              onClick={() => {
                if (current?.id === s.id) return
                setWeek(null)
                setNextWeek(null)
                setNextPending(false)
                setClosure(undefined)
                setAttendance(undefined)
                setLoading(true)
                setCurrent(s)
              }}
            >
              {sectionLabel(s)}
            </button>
          ))}
        </div>
      )}

      {error && <p className="error">{error}</p>}
      {loading && !error && <Loading label="Cargando tu semana…" hero={false} />}
      {!loading && !error && sections.length === 0 && (
        <p className="home-empty">Aún no tienes secciones asignadas. Pide a la dirección de tu institución que te asigne una.</p>
      )}

      {week && current && (
        <>
          <div className="desk-top">
            <div className="desk-days">
              <DayClasses
                title={`Sesiones del ${dayLabel(week.today)}`}
                blocks={todayBlocks}
                isToday
                empty="Hoy no hay clases en el horario de esta sección."
                onOpen={openClass}
              />
              <DayClasses
                title={nextDate ? `Para preparar: ${dayLabel(nextDate)}` : 'Próximas clases'}
                blocks={nextBlocks}
                isToday={false}
                empty="No hay más clases en el horario cercano."
                onOpen={openClass}
                waiting={nextPending}
              />
            </div>
            <DeskCards
              week={week}
              closure={closure}
              attendance={attendance}
              hasClassesToday={todayBlocks.some((b) => b.mine)}
              onOpenUnit={onOpenUnit}
              onOpenClosure={() => onOpenClosure(current)}
              onTakeAttendance={() => onTakeAttendance(current)}
            />
          </div>
          <WeekGrid week={week} onOpen={openClass} />
        </>
      )}

      <ChainTrack />
    </div>
  )
}
