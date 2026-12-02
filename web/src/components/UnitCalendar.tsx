import { useEffect, useMemo, useState } from 'react'
import { getWeek } from '../services/api'
import type { UnitDetail, Week, WeekBlock } from '../services/api'
import Tocapu from './Tocapu'
import Loading from './Loading'
import { threadOf } from './tejido'
import type { Weave } from './tejido'
import { addDays, isoDate, parseDate, weekRange, weekStarts } from './fechas'

// Toda la unidad en el horario: una cuadrícula por semana, como la semana del escritorio
// pero con las semanas de la unidad una debajo de otra. Cada clase muestra la sesión que
// tiene asignada; las sesiones todavía sin fecha se avisan aparte.

const MAX_WEEKS = 6
const DAY_SHORT = ['', 'Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom']

type Session = UnitDetail['sessions'][number]

interface Props {
  sectionId: number
  unit: UnitDetail
  onOpenSession: (sessionId: number) => void
}

// Lo aprobado está tejido, el borrador solo dibujado y lo que falta es telar vacío.
function weaveOf(s: Session): Weave {
  if (s.approved) return 'woven'
  return s.activities > 0 ? 'drawn' : 'bare'
}

const STATE: Record<Weave, string> = { woven: 'aprobada', drawn: 'borrador por revisar', bare: 'sin secuencia todavía' }

export default function UnitCalendar({ sectionId, unit, onOpenSession }: Props) {
  const [weeks, setWeeks] = useState<Week[] | null>(null)
  const [failed, setFailed] = useState(false)
  const { startDate, endDate } = unit

  useEffect(() => {
    if (!startDate || !endDate) return
    let alive = true
    Promise.all(weekStarts(startDate, endDate, MAX_WEEKS).map((monday) => getWeek(sectionId, monday)))
      .then((list) => alive && setWeeks(list))
      .catch(() => alive && setFailed(true))
    return () => {
      alive = false
    }
  }, [sectionId, startDate, endDate])

  // Las sesiones se buscan en la unidad, que se actualiza mientras se preparan: el estado
  // de cada clase cambia solo, sin volver a pedir el horario.
  const sessions = useMemo(() => new Map(unit.sessions.map((s) => [s.id, s])), [unit.sessions])

  if (!startDate || !endDate) return null
  if (failed) {
    return <p className="home-empty">No se pudo cargar el horario de la unidad. Las sesiones están abajo.</p>
  }
  if (!weeks) return <Loading label="Cargando el horario de la unidad…" layout="rows" hero={false} />

  // Los mismos días y horas en todas las semanas, para que las cuadrículas queden alineadas.
  const all = weeks.flatMap((w) => w.blocks)
  const days = [...new Set(all.map((b) => b.dayOfWeek))].sort()
  // De la hora más temprana a la más tarde: "8:00" va antes que "11:30", aunque como texto no.
  const minutes = (hhmm: string) => {
    const [h, m] = hhmm.split(':').map(Number)
    return h * 60 + m
  }
  const starts = [...new Set(all.map((b) => b.start))].sort((a, b) => minutes(a) - minutes(b))
  // La API devuelve como "hoy" la fecha que se pidió, que aquí es el lunes de cada semana:
  // el día de hoy se toma de este dispositivo.
  const today = isoDate(new Date())
  const placed = new Set(all.filter((b) => b.session?.unitId === unit.id).map((b) => b.session!.id))
  const undated = unit.sessions.filter((s) => !placed.has(s.id)).length

  if (days.length === 0) return <p className="home-empty">Esta sección no tiene clases en su horario.</p>

  function cell(b: WeekBlock | undefined) {
    // Antes del inicio o después del fin de la unidad la celda queda vacía y atenuada.
    if (!b || b.date < startDate! || b.date > endDate!) return null
    if (!b.mine) {
      return (
        <>
          <span className="desk-cell-area">{b.area}</span>
          <span className="desk-cell-sub">otro docente</span>
        </>
      )
    }
    // Una clase aplazada ya no tiene sesión: queda como constancia, con la sesión que se aplazó.
    if (b.outcome === 'APLAZADA') {
      const p = b.postponed
      return (
        <>
          <span className="desk-cell-area">{b.area}</span>
          <span className="desk-cell-sub is-postponed">No se logró</span>
          {p && (
            <span className="desk-cell-sub is-clamp">
              {p.number}/{p.total}. {p.title}
            </span>
          )}
        </>
      )
    }
    const session = b.session && b.session.unitId === unit.id ? sessions.get(b.session.id) : undefined
    if (!session) {
      // Una clase libre dice la sesión que le toca (en cursiva, porque todavía no es suya);
      // si el curso ya no tiene sesiones por ubicar, queda «Sin sesión».
      const next = b.suggestion
      return (
        <>
          <span className="desk-cell-area">{b.area}</span>
          {next ? (
            <span className="desk-cell-sub is-suggested" title="La sesión que le toca a esta clase; todavía no está ubicada">
              {next.number}/{next.total}. {next.title ?? 'Por definir'}
            </span>
          ) : (
            <span className="desk-cell-sub">Sin sesión</span>
          )}
        </>
      )
    }
    const thread = threadOf(b.area)
    const weave = weaveOf(session)
    // El número es el de la sesión en su curso y el total cuántas tiene el curso en la unidad
    // («4/7»), igual que en el inicio.
    const number = b.session?.number ?? session.number
    const total = b.session?.total
    return (
      <button
        type="button"
        className="desk-cell-btn"
        onClick={() => onOpenSession(session.id)}
        aria-label={`${b.area}, ${DAY_SHORT[b.dayOfWeek]} ${parseDate(b.date).getDate()}, ${b.start}: sesión ${number}${total ? ` de ${total}` : ''}, ${session.title}. ${b.outcome === 'LOGRADA' ? 'Lograda' : b.postponedFrom ? `Aplazada del ${parseDate(b.postponedFrom).getDate()}` : STATE[weave]}`}
      >
        <Tocapu motif={thread.motif} dye={thread.dye} weave={weave} size={16} />
        <span className="desk-cell-area">{b.area}</span>
        <span className={weave === 'drawn' && b.outcome !== 'LOGRADA' ? 'desk-cell-sub is-draft' : 'desk-cell-sub'}>
          {b.outcome === 'LOGRADA' && <span className="desk-cell-tag is-done">Lograda · </span>}
          {!b.outcome && b.postponedFrom && <span className="desk-cell-tag is-moved">Aplazada · </span>}
          {total ? `${number}/${total}` : number}. {session.title}
        </span>
      </button>
    )
  }

  return (
    <section className="unit-cal" aria-labelledby="unit-cal-title">
      <h2 id="unit-cal-title" className="home-label">
        La unidad en tu horario · {weeks.length === 1 ? '1 semana' : `${weeks.length} semanas`}
      </h2>
      <p className="unit-cal-lead">
        Cada clase muestra su sesión. El tocapu tejido es una sesión aprobada, el dibujado un borrador y el vacío una
        sesión sin secuencia. En verde, las clases que lograste; en rojo, las que no se lograron; en amarillo, las sesiones aplazadas
        a otra clase.
        {undated > 0 &&
          ` ${undated === 1 ? 'Una sesión todavía no tiene fecha' : `${undated} sesiones todavía no tienen fecha`}: ubícalas desde la clase que corresponda.`}
      </p>

      {weeks.map((week, n) => {
        const dateOf = (d: number) => addDays(week.weekStart, d - 1)
        const titleId = `unit-cal-week-${n}`
        return (
          <div key={week.weekStart} className="unit-cal-week">
            <h3 id={titleId} className="unit-cal-week-title">
              <span className="unit-cal-week-num">Semana {n + 1}</span>
              <span className="unit-cal-week-range">{weekRange(week.weekStart)}</span>
            </h3>
            <div className="desk-week-scroll">
              <table className="desk-grid" aria-labelledby={titleId}>
                <thead>
                  <tr>
                    <th scope="col"><span className="sr-only">Hora</span></th>
                    {days.map((d) => (
                      <th key={d} scope="col" className={dateOf(d) === today ? 'is-today' : undefined}>
                        {dateOf(d) === today ? 'Hoy' : DAY_SHORT[d]} {parseDate(dateOf(d)).getDate()}
                      </th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {starts.map((s) => (
                    <tr key={s}>
                      <th scope="row">{s}</th>
                      {days.map((d) => {
                        const b = week.blocks.find((x) => x.dayOfWeek === d && x.start === s)
                        const date = dateOf(d)
                        const outside = date < startDate || date > endDate
                        const cls = [
                          'desk-cell',
                          date === today && 'is-today',
                          date < today && 'is-past',
                          outside && 'is-outside',
                          b && !b.mine && !outside && 'is-other',
                          !outside && b?.mine && b.outcome && (b.outcome === 'LOGRADA' ? 'is-done' : 'is-postponed'),
                          !outside && b?.mine && !b.outcome && b.session && b.postponedFrom && 'is-moved',
                        ]
                          .filter(Boolean)
                          .join(' ')
                        return (
                          <td key={d} className={cls}>
                            {cell(b)}
                          </td>
                        )
                      })}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )
      })}
    </section>
  )
}
