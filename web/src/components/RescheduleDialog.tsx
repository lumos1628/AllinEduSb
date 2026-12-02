import { useEffect, useId, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { decideReschedule, proposeReschedule } from '../services/api'
import type { RescheduleInput, RescheduleItem, RescheduleProposal, RescheduleReason, Section } from '../services/api'
import type { ClassInfo } from './ClassView'

// Reacomodo (UC-24): la docente cuenta qué pasó con la clase, el sistema propone cómo
// correr las sesiones siguientes y ella aplica o descarta. Nada se mueve antes (Regla 0a);
// si algo no cabe, ella elige qué queda sin fecha (Regla 0b).

interface Props {
  section: Section
  info: ClassInfo
  onApplied: () => void
  // El botón que abre el diálogo y el motivo con el que arranca (por defecto, según si la clase ya pasó)
  label?: string
  className?: string
  initialReason?: RescheduleReason
}

type Step =
  | { kind: 'ask' }
  | { kind: 'proposal'; proposal: RescheduleProposal; shownAt: string }
  | { kind: 'done'; moved: number; unscheduled: number }

function shortDate(iso: string): string {
  const [y, m, d] = iso.split('-').map(Number)
  return new Intl.DateTimeFormat('es-PE', { weekday: 'short', day: 'numeric', month: 'short' }).format(new Date(y, m - 1, d))
}

// La fecha de hoy en el dispositivo, como AAAA-MM-DD.
function todayIso(): string {
  const now = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
}

function where(item: RescheduleItem): string {
  if (item.outcome === 'NO_CABE') return 'No cabe antes del fin de la unidad'
  if (item.outcome === 'SIN_FECHA') return 'Queda en la unidad, sin fecha'
  return `Pasa al ${shortDate(item.to!.date)} · ${item.to!.start}`
}

export default function RescheduleDialog({
  section,
  info,
  onApplied,
  label = 'Reacomodar la unidad',
  className = 'btn-quiet slot-new',
  initialReason,
}: Props) {
  const dialogRef = useRef<HTMLDialogElement>(null)
  const overflowRef = useRef<HTMLParagraphElement>(null)
  const id = useId()
  const [step, setStep] = useState<Step>({ kind: 'ask' })
  const [reason, setReason] = useState<RescheduleReason>(
    initialReason ?? (info.date <= todayIso() ? 'NO_SE_LOGRO' : 'ACTIVIDAD'),
  )
  const [activity, setActivity] = useState('')
  const [wholeDay, setWholeDay] = useState(false)
  const [leaveOut, setLeaveOut] = useState<number[]>([])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const happened = info.date <= todayIso()
  // Tras aplicar, esta clase ya no tiene la misma sesión: al cerrar se vuelve a la semana.
  const appliedRef = useRef(false)
  const onAppliedRef = useRef(onApplied)
  useEffect(() => {
    onAppliedRef.current = onApplied
  }, [onApplied])

  // Al cerrar (botón, Esc o gesto de volver) todo vuelve al inicio para la próxima vez.
  useEffect(() => {
    const dialog = dialogRef.current
    if (!dialog) return
    function reset() {
      if (appliedRef.current) {
        onAppliedRef.current()
        return
      }
      setStep({ kind: 'ask' })
      setLeaveOut([])
      setError('')
      setBusy(false)
    }
    dialog.addEventListener('close', reset)
    return () => dialog.removeEventListener('close', reset)
  }, [])

  function input(nextLeaveOut: number[]): RescheduleInput {
    return {
      slotId: info.slotId,
      date: info.date,
      reason,
      wholeDay: reason === 'ACTIVIDAD' && wholeDay,
      activity: reason === 'ACTIVIDAD' && activity.trim() ? activity.trim() : null,
      leaveOut: nextLeaveOut,
    }
  }

  async function ask(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError('')
    try {
      const proposal = await proposeReschedule(section.id, input([]))
      setLeaveOut([])
      setStep({ kind: 'proposal', proposal, shownAt: new Date().toISOString() })
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo calcular la propuesta')
    } finally {
      setBusy(false)
    }
  }

  // Cambiar qué queda sin fecha recalcula la propuesta; no aplica nada.
  async function toggleLeaveOut(sessionId: number, shownAt: string) {
    const next = leaveOut.includes(sessionId) ? leaveOut.filter((s) => s !== sessionId) : [...leaveOut, sessionId]
    setLeaveOut(next)
    setBusy(true)
    setError('')
    try {
      const proposal = await proposeReschedule(section.id, input(next))
      setStep({ kind: 'proposal', proposal, shownAt })
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo recalcular la propuesta')
    } finally {
      setBusy(false)
    }
  }

  async function decide(e: FormEvent, proposal: RescheduleProposal, shownAt: string) {
    e.preventDefault()
    const apply = (e.nativeEvent as SubmitEvent).submitter?.getAttribute('value') === 'apply'
    if (apply && proposal.overflow > 0) {
      setError('')
      overflowRef.current?.focus()
      return
    }
    setBusy(true)
    setError('')
    try {
      await decideReschedule(section.id, input(leaveOut), apply, shownAt)
      if (apply) {
        appliedRef.current = true
        setStep({
          kind: 'done',
          moved: proposal.items.filter((i) => i.outcome === 'SE_CORRE').length,
          unscheduled: proposal.items.filter((i) => i.outcome === 'SIN_FECHA').length,
        })
      } else {
        dialogRef.current?.close()
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo guardar tu decisión')
      setBusy(false)
    }
  }

  const titleId = `${id}-title`

  return (
    <>
      <button type="button" className={className} onClick={() => dialogRef.current?.showModal()}>
        {label}
      </button>

      <dialog ref={dialogRef} className="resched" aria-labelledby={titleId}>
        {step.kind === 'ask' && (
          <form onSubmit={ask} className="resched-body">
            <h2 id={titleId} className="resched-title">¿Qué pasó con esta clase?</h2>
            <p className="resched-lead">
              {info.area}, {shortDate(info.date)} a las {info.start}. Te propongo cómo correr las sesiones que siguen;
              no cambia ninguna fecha hasta que tú la apliques.
            </p>

            <fieldset className="resched-reasons">
              <legend className="sr-only">Qué pasó</legend>
              <label className="resched-option">
                <input
                  type="radio"
                  name="reason"
                  value="NO_SE_LOGRO"
                  checked={reason === 'NO_SE_LOGRO'}
                  disabled={!happened}
                  onChange={() => setReason('NO_SE_LOGRO')}
                />
                <span>
                  <span className="resched-option-title">Se dictó, pero no se logró</span>
                  <span className="resched-option-sub">
                    {happened ? 'La sesión sigue en la próxima clase' : 'Disponible cuando la clase ya se haya dictado'}
                  </span>
                </span>
              </label>
              <label className="resched-option">
                <input
                  type="radio"
                  name="reason"
                  value="ACTIVIDAD"
                  checked={reason === 'ACTIVIDAD'}
                  onChange={() => setReason('ACTIVIDAD')}
                />
                <span>
                  <span className="resched-option-title">Una actividad ocupó la hora</span>
                  <span className="resched-option-sub">Actuación, simulacro, encargo de la UGEL…</span>
                </span>
              </label>
            </fieldset>

            {reason === 'ACTIVIDAD' && (
              <div className="resched-activity">
                <label htmlFor={`${id}-activity`} className="resched-label">
                  ¿Qué actividad? <span className="resched-optional">(opcional)</span>
                </label>
                <input
                  id={`${id}-activity`}
                  name="activity"
                  type="text"
                  maxLength={180}
                  enterKeyHint="done"
                  value={activity}
                  onChange={(e) => setActivity(e.target.value)}
                />
                <label className="resched-check">
                  <input type="checkbox" name="wholeDay" checked={wholeDay} onChange={(e) => setWholeDay(e.target.checked)} />
                  <span>Ocupó todo el día: corre también las otras clases de ese día</span>
                </label>
              </div>
            )}

            {error && (
              <p className="error" role="alert">
                {error}
              </p>
            )}

            <div className="resched-actions">
              <button type="submit" className="home-take" disabled={busy}>
                {busy ? 'Calculando…' : 'Ver la propuesta'}
              </button>
              <button type="button" className="btn-quiet" onClick={() => dialogRef.current?.close()}>
                Cancelar
              </button>
            </div>
          </form>
        )}

        {step.kind === 'proposal' && (
          <form onSubmit={(e) => decide(e, step.proposal, step.shownAt)} className="resched-body">
            <h2 id={titleId} className="resched-title">Así quedaría la unidad</h2>
            <p className="resched-lead">
              {step.proposal.unitTitle} · termina el {shortDate(step.proposal.unitEnd)}
            </p>

            {step.proposal.items.length === 0 ? (
              <p className="resched-empty">No hay nada que correr: las clases que siguen ya tienen espacio.</p>
            ) : (
              <ol className="resched-list" aria-busy={busy}>
                {step.proposal.items.map((item) => (
                  <li key={item.sessionId} className={`resched-item is-${item.outcome.toLowerCase().replace('_', '-')}`}>
                    <span className="resched-item-title">
                      {item.title}
                      {item.approved && <span className="resched-tag">Aprobada</span>}
                    </span>
                    <span className="resched-item-move">
                      <span className="resched-from">
                        {shortDate(item.from.date)} · {item.from.start}
                      </span>
                      <span aria-hidden="true"> → </span>
                      <span className="resched-to">{where(item)}</span>
                    </span>
                    <label className="resched-check">
                      <input
                        type="checkbox"
                        checked={leaveOut.includes(item.sessionId)}
                        disabled={busy}
                        onChange={() => toggleLeaveOut(item.sessionId, step.shownAt)}
                      />
                      <span>Dejarla sin fecha</span>
                    </label>
                  </li>
                ))}
              </ol>
            )}

            <p
              ref={overflowRef}
              tabIndex={-1}
              role="status"
              className={step.proposal.overflow > 0 ? 'resched-overflow' : 'sr-only'}
            >
              {step.proposal.overflow === 0
                ? ''
                : step.proposal.overflow === 1
                  ? 'Una sesión no cabe antes del fin de la unidad. Elige cuál queda sin fecha: tú decides qué se recorta.'
                  : `${step.proposal.overflow} sesiones no caben antes del fin de la unidad. Elige cuáles quedan sin fecha: tú decides qué se recorta.`}
            </p>

            {step.proposal.items.some((i) => i.approved) && (
              <p className="desk-unit-meta">Las sesiones aprobadas siguen aprobadas: solo cambia su fecha.</p>
            )}

            {error && (
              <p className="error" role="alert">
                {error}
              </p>
            )}

            <div className="resched-actions">
              {step.proposal.items.length > 0 && (
                <button type="submit" name="decision" value="apply" className="home-take" disabled={busy}>
                  Aplicar el reacomodo
                </button>
              )}
              <button type="submit" name="decision" value="discard" className="btn-quiet" disabled={busy}>
                {step.proposal.items.length > 0 ? 'Descartar' : 'Cerrar'}
              </button>
              <button type="button" className="link resched-back" onClick={() => setStep({ kind: 'ask' })}>
                Cambiar lo que pasó
              </button>
            </div>
          </form>
        )}

        {step.kind === 'done' && (
          <div className="resched-body">
            <h2 id={titleId} className="resched-title">Listo, la unidad se reacomodó</h2>
            <p className="resched-lead" role="status">
              {step.moved === 1 ? 'Una sesión cambió de fecha' : `${step.moved} sesiones cambiaron de fecha`}
              {step.unscheduled > 0 &&
                (step.unscheduled === 1
                  ? ' y una quedó en la unidad sin fecha.'
                  : ` y ${step.unscheduled} quedaron en la unidad sin fecha.`)}
              {step.unscheduled === 0 && '.'} Las encuentras en tu semana.
            </p>
            <div className="resched-actions">
              <button type="button" className="home-take" onClick={() => dialogRef.current?.close()}>
                Ver mi semana
              </button>
            </div>
          </div>
        )}
      </dialog>
    </>
  )
}
