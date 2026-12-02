import { useEffect, useMemo, useRef, useState } from 'react'
import { getAttendance, getSectionStudents, saveAttendance } from '../services/api'
import type {
  AttendanceEntry,
  AttendanceRecord,
  AttendanceStatus,
  Section,
  Student,
} from '../services/api'
import BackLink from './BackLink'
import Icon from './Icon'
import Loading from './Loading'

interface Props {
  section: Section
  onBack: () => void
}

// Cada clic en la tarjeta avanza al siguiente estado. Tras PRESENTE va AUSENTE
// porque marcar faltas es lo más frecuente cuando todos parten como presentes.
const NEXT_STATUS: Record<AttendanceStatus, AttendanceStatus> = {
  PRESENTE: 'AUSENTE',
  AUSENTE: 'TARDANZA',
  TARDANZA: 'PRESENTE',
}

const STATUS_LABEL: Record<AttendanceStatus, string> = {
  PRESENTE: 'Asistió',
  AUSENTE: 'Faltó',
  TARDANZA: 'Tardanza',
}

const prefersReducedMotion = () =>
  window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false

interface CardProps {
  student: Student
  status: AttendanceStatus
  index: number
  disabled: boolean
  onCycle: () => void
}

// Tarjeta de alumno. Al cambiar de estado, el nuevo color se expande como tinta
// desde el punto donde se hizo clic y el sello del estado aparece con un rebote.
function StudentCard({ student, status, index, disabled, onCycle }: CardProps) {
  const [shown, setShown] = useState(status)
  const [from, setFrom] = useState(status)
  const [inkKey, setInkKey] = useState(0)
  const [origin, setOrigin] = useState('0px 50%')

  // Patrón "estado derivado de props": detecta el cambio durante el render.
  if (status !== shown) {
    setFrom(shown)
    setShown(status)
    setInkKey((k) => k + 1)
  }

  const statusClass = status.toLowerCase()

  return (
    <li className={`roll-item status-${statusClass}`} style={{ '--i': Math.min(index, 10) } as React.CSSProperties}>
      <span className="roll-dot" aria-hidden="true" />
      <button
        type="button"
        className={`student-card status-${statusClass} from-${from.toLowerCase()}`}
        disabled={disabled}
        onClick={(e) => {
          const rect = e.currentTarget.getBoundingClientRect()
          // Con teclado no hay coordenadas: la tinta sale del borde izquierdo.
          if (e.clientX || e.clientY) setOrigin(`${e.clientX - rect.left}px ${e.clientY - rect.top}px`)
          onCycle()
        }}
        aria-label={`${index + 1}. ${student.name}: ${STATUS_LABEL[status]}. Activa para cambiar.`}
      >
        {inkKey > 0 && (
          <span
            key={inkKey}
            className="ink"
            style={{ '--origin': origin } as React.CSSProperties}
            onAnimationEnd={() => setOrigin('0px 50%')}
            aria-hidden="true"
          />
        )}
        <span className="student-num" aria-hidden="true">{index + 1}</span>
        <span className="student-info">
          <span className="student-name">{student.name}</span>
          <small className="student-code">{student.code}</small>
        </span>
        <span key={`stamp-${inkKey}`} className="stamp">
          {STATUS_LABEL[status]}
        </span>
      </button>
    </li>
  )
}

// Atajos al primer y al último alumno, junto a «Guardar» en la barra de abajo
// (no flotan sobre la lista). Cada uno se apaga si no hay hacia dónde ir.
function ScrollButtons({ target }: { target: React.RefObject<HTMLOListElement | null> }) {
  const [canUp, setCanUp] = useState(false)
  const [canDown, setCanDown] = useState(false)

  useEffect(() => {
    function update() {
      const doc = document.documentElement
      setCanUp(window.scrollY > 120)
      setCanDown(window.scrollY + window.innerHeight < doc.scrollHeight - 120)
    }
    update()
    window.addEventListener('scroll', update, { passive: true })
    window.addEventListener('resize', update)
    return () => {
      window.removeEventListener('scroll', update)
      window.removeEventListener('resize', update)
    }
  }, [])

  function go(edge: 'first' | 'last') {
    const list = target.current
    const item = edge === 'first' ? list?.firstElementChild : list?.lastElementChild
    item?.scrollIntoView({
      behavior: prefersReducedMotion() ? 'auto' : 'smooth',
      block: edge === 'first' ? 'center' : 'end',
    })
  }

  return (
    <>
      <button type="button" className="fab" onClick={() => go('first')} aria-label="Ir al primer alumno" disabled={!canUp}>
        <Icon name="up" size={20} />
      </button>
      <button type="button" className="fab" onClick={() => go('last')} aria-label="Ir al último alumno" disabled={!canDown}>
        <Icon name="down" size={20} />
      </button>
    </>
  )
}

// "2026-11-01" → "domingo, 1 de noviembre", leído en hora local
function longDate(iso: string): string {
  const [y, m, d] = iso.split('-').map(Number)
  return new Intl.DateTimeFormat('es-PE', { weekday: 'long', day: 'numeric', month: 'long' }).format(new Date(y, m - 1, d))
}

const plural = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`

// Fecha de hoy en hora LOCAL (no UTC): evita que de noche aparezca el día equivocado
function today(): string {
  const d = new Date()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${d.getFullYear()}-${month}-${day}`
}

export default function Attendance({ section, onBack }: Props) {
  const [students, setStudents] = useState<Student[]>([])
  // Separa "todavía no llegó la lista" de "la sección no tiene alumnos"
  const [studentsLoaded, setStudentsLoaded] = useState(false)
  const [date, setDate] = useState(today())
  const [statuses, setStatuses] = useState<Record<number, AttendanceStatus>>({})
  const [saved, setSaved] = useState<AttendanceRecord[]>([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const listRef = useRef<HTMLOListElement>(null)

  // Carga los alumnos de la sección una sola vez
  useEffect(() => {
    let cancelled = false
    getSectionStudents(section.id)
      .then((list) => {
        if (cancelled) return
        setStudents(list)
        setStudentsLoaded(true)
      })
      .catch(() => {
        if (!cancelled) setError('No se pudieron cargar los alumnos. Revisa tu conexión y vuelve a abrir la lista.')
      })
    return () => {
      cancelled = true
    }
  }, [section.id])

  // Cada vez que cambian los alumnos o la fecha, carga la asistencia de ese día.
  // El flag "cancelled" evita que una respuesta lenta pise los cambios del usuario.
  useEffect(() => {
    if (students.length === 0) return
    let cancelled = false

    const allPresent: Record<number, AttendanceStatus> = Object.fromEntries(
      students.map((s) => [s.id, 'PRESENTE']),
    )

    getAttendance(section.id, date)
      .then((records) => {
        if (cancelled) return
        setSaved(records)
        setStatuses(
          records.length > 0
            ? Object.fromEntries(records.map((r) => [r.studentId, r.status]))
            : allPresent,
        )
      })
      .catch(() => {
        if (cancelled) return
        setSaved([])
        setStatuses(allPresent)
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [section.id, date, students])

  const statusOf = (id: number): AttendanceStatus => statuses[id] ?? 'PRESENTE'

  // Conteo en vivo de lo marcado en pantalla (aún no guardado)
  const counts = useMemo(() => {
    const c: Record<AttendanceStatus, number> = { PRESENTE: 0, AUSENTE: 0, TARDANZA: 0 }
    for (const s of students) c[statuses[s.id] ?? 'PRESENTE']++
    return c
  }, [students, statuses])

  function setAll(value: AttendanceStatus) {
    setStatuses(Object.fromEntries(students.map((s) => [s.id, value])))
  }

  function cycle(id: number) {
    setStatuses((prev) => ({ ...prev, [id]: NEXT_STATUS[prev[id] ?? 'PRESENTE'] }))
  }

  // Lo que se ve en pantalla contra lo último guardado para ese día
  const savedStatus = useMemo(() => new Map(saved.map((r) => [r.studentId, r.status])), [saved])
  const dirty = saved.length === 0 || students.some((s) => savedStatus.get(s.id) !== statusOf(s.id))

  async function handleSave() {
    setSaving(true)
    setError('')
    const attendance: AttendanceEntry[] = students.map((s) => ({
      studentId: s.id,
      status: statusOf(s.id),
    }))
    try {
      setSaved(await saveAttendance(section.id, date, attendance))
    } catch {
      setError('No se pudo guardar la asistencia. Revisa tu conexión e inténtalo de nuevo.')
    } finally {
      setSaving(false)
    }
  }

  const ready = students.length > 0 && Object.keys(statuses).length > 0
  const isToday = date === today()
  const label = `${section.grado.trim().split(/\s+/)[0]} ${section.nombre}`
  const saveLabel = saving ? 'Guardando…' : 'Guardar asistencia'

  const saveState = saving ? null : saved.length === 0 ? (
    <p className="roll-state">Aún no se guarda la asistencia de este día.</p>
  ) : dirty ? (
    <p className="roll-state is-dirty">Hay cambios sin guardar.</p>
  ) : (
    <p className="roll-state is-saved">
      <Icon name="check" size={18} />
      Asistencia guardada
    </p>
  )

  return (
    <div className="roll-screen">
      <BackLink label="Inicio" onClick={onBack} />

      <div className="doc-hero">
        <p className="home-greet">{isToday ? `Hoy, ${longDate(date)}` : longDate(date)}</p>
        <h1 className="doc-title">Asistencia de {label}</h1>
      </div>

      {error && <p className="error" role="alert">{error}</p>}
      {/* La silueta se queda hasta tener la lista y lo marcado ese día; al cambiar de
          fecha la lista sigue a la vista, en pausa, mientras llega el otro día. */}
      {!ready && !error && !(studentsLoaded && students.length === 0) && (
        <Loading label="Cargando la lista…" layout="roll" hero={false} />
      )}
      {studentsLoaded && students.length === 0 && (
        <p className="home-empty">Esta sección todavía no tiene estudiantes matriculados.</p>
      )}

      {ready && (
        <div className="roll-cols">
          <section aria-labelledby="roll-title">
            <div className="roll-head">
              <h2 id="roll-title" className="home-label">{plural(students.length, 'estudiante', 'estudiantes')}</h2>
              <p className="roll-hint">Toca a quien faltó o llegó tarde: asistió, faltó, tardanza.</p>
            </div>
            <ol className="roll-list" ref={listRef} aria-label="Lista de alumnos">
              {students.map((s, i) => (
                <StudentCard
                  key={s.id}
                  student={s}
                  status={statusOf(s.id)}
                  index={i}
                  disabled={loading}
                  onCycle={() => cycle(s.id)}
                />
              ))}
            </ol>
          </section>

          <aside className="roll-panel" aria-label="Fecha y conteo">
            <label className="roll-date">
              <span>Fecha</span>
              <input
                type="date"
                value={date}
                max={today()}
                onChange={(e) => {
                  if (!e.target.value) return
                  setDate(e.target.value)
                  setLoading(true)
                }}
              />
            </label>

            <dl className="roll-counts" aria-live="polite">
              <div className="roll-count count-present">
                <dt>Asistieron</dt>
                <dd>{counts.PRESENTE}</dd>
              </div>
              <div className="roll-count count-late">
                <dt>Tardanzas</dt>
                <dd>{counts.TARDANZA}</dd>
              </div>
              <div className="roll-count count-absent">
                <dt>Faltaron</dt>
                <dd>{counts.AUSENTE}</dd>
              </div>
            </dl>

            <button className="btn-quiet roll-all" onClick={() => setAll('PRESENTE')} disabled={loading || counts.PRESENTE === students.length}>
              Marcar a todos como presentes
            </button>
            <button className="home-take roll-save" onClick={handleSave} disabled={loading || saving}>
              {saveLabel}
            </button>
            <div role="status">{saveState}</div>
          </aside>
        </div>
      )}

      {ready && (
        <>
          <div className="actions roll-bar">
            <ScrollButtons target={listRef} />
            <button className="home-take" onClick={handleSave} disabled={loading || saving}>
              {saveLabel}
            </button>
          </div>
        </>
      )}
    </div>
  )
}
