import { useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { clearAchieved, getSession, markAchieved } from '../services/api'
import type { ClassOutcome, Section, SessionDetail } from '../services/api'
import Tocapu from './Tocapu'
import Icon from './Icon'
import { threadOf } from './tejido'
import type { Weave } from './tejido'
import BackLink from './BackLink'
import Loading from './Loading'
import ClassFlow from './ClassFlow'
import RescheduleDialog from './RescheduleDialog'
import { isoDate } from './fechas'

export interface ClassInfo {
  slotId: number
  date: string
  start: string
  end: string
  area: string
  // Lo que la docente validó de la clase (nulo si todavía no)
  outcome?: ClassOutcome | null
  // Si la sesión de esta clase llegó aquí porque no se logró en otra, la fecha de esa clase
  postponedFrom?: string | null
}

interface Props {
  section: Section
  info: ClassInfo
  sessionId: number
  onBack: () => void
  onOpenSession: () => void
  onOpenInstrument: () => void
  onRescheduled: () => void
  // La docente validó (o deshizo) la clase: la pantalla de arriba guarda el cambio en el historial
  onOutcome: (outcome: ClassOutcome | null) => void
}

const INSTRUMENT_TYPE: Record<string, string> = {
  ESCALA_VALORACION: 'La escala valorativa',
  LISTA_COTEJO: 'La lista de cotejo',
  RUBRICA: 'La rúbrica',
}

function longDate(iso: string): string {
  const [y, m, d] = iso.split('-').map(Number)
  return new Intl.DateTimeFormat('es-PE', { weekday: 'long', day: 'numeric', month: 'long' }).format(new Date(y, m - 1, d))
}

// "2026-11-17" -> "17 nov."
function shortDay(iso: string): string {
  const [y, m, d] = iso.split('-').map(Number)
  return new Intl.DateTimeFormat('es-PE', { day: 'numeric', month: 'short' }).format(new Date(y, m - 1, d))
}

interface OptionProps {
  icon: ReactNode
  title: string
  sub: string
  tone?: 'gold' | 'blue' | 'green' | 'purple'
  onClick?: () => void
  soon?: boolean
}

function Option({ icon, title, sub, tone = 'blue', onClick, soon }: OptionProps) {
  const body = (
    <>
      <span className={`class-opt-icon is-${tone}`} aria-hidden="true">{icon}</span>
      <span className="class-card-text">
        <span className="class-card-area">{title}</span>
        <span className="class-card-sub">{sub}</span>
      </span>
      {soon ? <span className="class-soon">Próximamente</span> : <Icon name="next" size={20} className="class-opt-arrow" />}
    </>
  )
  if (soon) return <div className="class-card class-opt is-soon">{body}</div>
  return (
    <button className="class-card class-opt" onClick={onClick}>
      {body}
    </button>
  )
}

type Material = SessionDetail['materials'][number]

// Lo que hay que llevar a la clase, para marcarlo mientras se alista. Queda en este dispositivo.
function ReadyList({ sessionId, materials }: { sessionId: number; materials: Material[] }) {
  const key = `allinedu_listo_${sessionId}`
  const [done, setDone] = useState<string[]>(() => {
    try {
      const saved: unknown = JSON.parse(localStorage.getItem(key) ?? '[]')
      return Array.isArray(saved) ? saved.filter((n): n is string => typeof n === 'string') : []
    } catch {
      return []
    }
  })
  const sorted = [...materials].sort((a, b) => Number(b.required) - Number(a.required))
  const ready = sorted.filter((m) => done.includes(m.name)).length

  function toggle(name: string) {
    const next = done.includes(name) ? done.filter((n) => n !== name) : [...done, name]
    setDone(next)
    try {
      localStorage.setItem(key, JSON.stringify(next))
    } catch {
      // Sin almacenamiento la lista dura solo esta visita
    }
  }

  return (
    <section className="desk-unit" aria-labelledby="ready-title">
      <h2 id="ready-title" className="home-label">
        Para tener listo
      </h2>
      <ul className="ready-list">
        {sorted.map((m) => (
          <li key={m.name}>
            <label className="ready-item">
              <input type="checkbox" checked={done.includes(m.name)} onChange={() => toggle(m.name)} />
              <span>
                <span className="ready-name">
                  {m.name}
                  {m.quantity ? ` · ${m.quantity}` : ''}
                </span>
                {m.required && <span className="ready-req">Obligatorio</span>}
              </span>
            </label>
          </li>
        ))}
      </ul>
      <p className="desk-unit-meta">
        {ready === sorted.length ? 'Todo listo' : `${ready} de ${sorted.length} listos`}
      </p>
    </section>
  )
}

export default function ClassView({
  section,
  info,
  sessionId,
  onBack,
  onOpenSession,
  onOpenInstrument,
  onRescheduled,
  onOutcome,
}: Props) {
  const [session, setSession] = useState<SessionDetail | null>(null)
  const [error, setError] = useState('')
  const [outcome, setOutcome] = useState<ClassOutcome | null>(info.outcome ?? null)
  const [resultBusy, setResultBusy] = useState(false)
  const [resultError, setResultError] = useState('')
  // Solo se valida una clase que ya se dictó o se está dictando: la fecha de hoy es la del dispositivo
  const happened = info.date <= isoDate(new Date())

  useEffect(() => {
    getSession(sessionId)
      .then(setSession)
      .catch(() => setError('No se pudo cargar la clase. Revisa tu conexión e inténtalo de nuevo.'))
  }, [sessionId])

  const status: { label: string; tone: string; weave: Weave } | null = !session
    ? null
    : session.activities.length === 0
      ? { label: 'Sin secuencia', tone: 'empty', weave: 'bare' }
      : session.approved
        ? { label: 'Lista', tone: 'ready', weave: 'woven' }
        : { label: 'Borrador por revisar', tone: 'draft', weave: 'drawn' }
  const thread = threadOf(info.area)

  // «Sí, se logró». El «no se logró» se aplaza con el reacomodo, que es quien deja la clase aplazada.
  async function change(achieve: boolean) {
    setResultBusy(true)
    setResultError('')
    try {
      const res = achieve
        ? await markAchieved(section.id, info.slotId, info.date)
        : await clearAchieved(section.id, info.slotId, info.date)
      setOutcome(res.outcome)
      onOutcome(res.outcome)
    } catch (e) {
      setResultError(e instanceof Error ? e.message : 'No se pudo guardar tu respuesta')
    } finally {
      setResultBusy(false)
    }
  }

  return (
    <div className="home">
      <BackLink label="Inicio" onClick={onBack} />

      <div className="doc-hero class-hero">
        <Tocapu motif={thread.motif} dye={thread.dye} weave={status?.weave ?? 'bare'} size={64} className="class-hero-knot" />
        <div>
          <p className="home-greet">
            {longDate(info.date)}, de {info.start} a {info.end} en {section.grado.split(' ')[0]} {section.nombre}
          </p>
          {/* El curso va chico; lo grande es la sesión que se dicta */}
          <p className="class-hero-sub">
            <span className="class-hero-area">{info.area}</span>
            {status && <span className={`class-state is-${status.tone}`}>{status.label}</span>}
            {info.postponedFrom && outcome === null && (
              <span className="class-state is-moved">Aplazada del {shortDay(info.postponedFrom)}</span>
            )}
          </p>
          <h1 className="doc-title class-hero-title">{session?.title ?? info.area}</h1>
        </div>
      </div>

      {error && <p className="error">{error}</p>}
      {!session && !error && <Loading label="Cargando la clase…" />}

      {session && (
        <div className="desk-top">
          <div className="class-main">
          <ul className="class-list" aria-label="Lo que tienes para esta clase">
            <li>
              <Option
                tone="blue"
                title="Ver la sesión"
                sub={
                  session.activities.length
                    ? `El documento completo · ${session.activities.length} actividades`
                    : 'Todavía sin secuencia: escríbela o pide un borrador'
                }
                onClick={onOpenSession}
                icon={<Icon name="doc" size={22} />}
              />
            </li>
            <li>
              {session.instrument ? (
                <Option
                  tone="purple"
                  title={INSTRUMENT_TYPE[session.instrument.type] ?? 'El instrumento'}
                  sub={`Con qué vas a mirar · ${session.instrument.criteria.length} criterios · para imprimir`}
                  onClick={onOpenInstrument}
                  icon={<Icon name="scale" size={22} />}
                />
              ) : (
                <Option
                  soon
                  tone="purple"
                  title="El instrumento"
                  sub="Esta sesión todavía no tiene criterios ni instrumento"
                  icon={<Icon name="scale" size={22} />}
                />
              )}
            </li>
            <li>
              <Option
                soon
                tone="gold"
                title="La ficha de los niños"
                sub="Lo que reciben los estudiantes, con su versión diferenciada"
                icon={<Icon name="sheet" size={22} />}
              />
            </li>
            <li>
              <Option
                soon
                tone="green"
                title="Anotar en clase"
                sub="Quién logró cada criterio, para que el cierre de bimestre se llene solo"
                icon={<Icon name="check" size={22} />}
              />
            </li>
          </ul>
          {/* Plegado: se abre cuando se quiere ver la clase paso a paso */}
          {session.activities.length > 0 && (
            <details className="class-flow">
              <summary className="class-flow-summary">Tu clase de un vistazo</summary>
              <ClassFlow
                activities={session.activities}
                dye={thread.dye}
                woven={session.approved}
                start={info.start}
                date={info.date}
              />
            </details>
          )}
          </div>

          <aside className="unit-side">
            <section
              className={outcome === 'LOGRADA' ? 'desk-unit class-result is-done' : 'desk-unit class-result'}
              aria-labelledby="result-title"
            >
              <h2 id="result-title" className="home-label">
                ¿Se logró la sesión?
              </h2>
              {outcome === 'LOGRADA' ? (
                <>
                  <p className="class-result-done" role="status">
                    <Icon name="check" size={22} />
                    Lograda
                  </p>
                  <p className="desk-unit-meta">La validaste tú. Si te equivocaste, puedes deshacerla.</p>
                  <button type="button" className="btn-quiet slot-new" onClick={() => change(false)} disabled={resultBusy}>
                    Deshacer
                  </button>
                </>
              ) : !happened ? (
                <p className="desk-unit-meta">Podrás validarla cuando se dicte la clase.</p>
              ) : (
                <>
                  <p className="desk-unit-meta">
                    Tú decides. Si no se logró, la sesión se aplaza y te propongo cómo correr las que siguen.
                  </p>
                  <div className="class-result-actions">
                    <button type="button" className="result-btn is-yes" onClick={() => change(true)} disabled={resultBusy}>
                      Sí, se logró
                    </button>
                    <RescheduleDialog
                      section={section}
                      info={info}
                      onApplied={onRescheduled}
                      label="No se logró · aplazar"
                      className="result-btn is-no"
                      initialReason="NO_SE_LOGRO"
                    />
                  </div>
                </>
              )}
              {resultError && (
                <p className="error" role="alert">
                  {resultError}
                </p>
              )}
              {outcome !== 'LOGRADA' && (
                <RescheduleDialog
                  section={section}
                  info={info}
                  onApplied={onRescheduled}
                  label="Una actividad ocupó la hora"
                  className="btn-quiet slot-new"
                  initialReason="ACTIVIDAD"
                />
              )}
            </section>
            {session.materials.length > 0 && <ReadyList sessionId={sessionId} materials={session.materials} />}
            {session.criteria.length > 0 && (
              <section className="desk-unit">
                <h2 className="home-label">Para decirles al empezar</h2>
                <p className="class-say">
                  «Hoy vamos a {session.purpose ? session.purpose.charAt(0).toLowerCase() + session.purpose.slice(1).replace(/\.$/, '') : 'trabajar juntos'}.
                  Voy a mirar {session.criteria.length === 1 ? 'una cosa' : `${session.criteria.length} cosas`}:{' '}
                  {session.criteria.map((c) => c.replace(/\.$/, '').toLowerCase()).join('; ')}.»
                </p>
                <p className="desk-unit-meta">
                  El currículo pide comunicar los criterios antes de empezar (CNEB, §VII). Dilo a tu manera si prefieres.
                </p>
              </section>
            )}
          </aside>
        </div>
      )}
    </div>
  )
}
