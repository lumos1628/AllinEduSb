import { useEffect, useState } from 'react'
import type { CSSProperties } from 'react'
import type { SessionActivity } from '../services/api'
import type { Dye } from './tejido'
import { MOMENT_LABEL, clock, isoDay, timeline, toMinutes, workMode } from './secuencia'

interface Props {
  activities: SessionActivity[]
  dye: Dye
  // Aprobada: la faja va tejida. Borrador: solo dibujada, como en el resto de la app
  woven: boolean
  // Hora de inicio de la clase: si llega, cada paso dice a qué hora empieza
  start?: string
  // Día de la clase: si es hoy y la clase está en curso, se marca el paso de ahora
  date?: string
  // Lista de pasos debajo de la faja
  steps?: boolean
}

// La clase de un vistazo: una faja con un tramo por paso, de ancho proporcional a sus minutos.
export default function ClassFlow({ activities, dye, woven, start, date, steps = true }: Props) {
  const [now, setNow] = useState(() => new Date())
  const live = start != null && date != null

  useEffect(() => {
    if (!live) return
    const id = window.setInterval(() => setNow(new Date()), 30_000)
    return () => window.clearInterval(id)
  }, [live])

  const { spans, total } = timeline(activities)
  if (total === 0) return null

  const base = start ? toMinutes(start) : 0
  const elapsed = live && date === isoDay(now) ? now.getHours() * 60 + now.getMinutes() - base : null
  const current = elapsed != null && elapsed >= 0 && elapsed < total ? elapsed : null
  const isNow = (from: number, to: number) => current != null && current >= from && current < to
  const at = (min: number) => (start ? clock(base + min) : `${min}′`)

  return (
    <div className={woven ? 'flow is-woven' : 'flow is-drawn'} style={{ '--flow-dye': `var(--dye-${dye})` } as CSSProperties}>
      <div className="flow-band" aria-hidden="true">
        {spans.map((s) => (
          <div key={`${s.moment}-${s.from}`} className={`flow-moment is-${s.moment.toLowerCase()}`} style={{ flexGrow: s.to - s.from }}>
            {s.steps.map((st) => (
              <span
                key={st.activity.id}
                className={isNow(st.from, st.to) ? 'flow-seg is-now' : 'flow-seg'}
                style={{ flexGrow: Math.max(st.to - st.from, 1) }}
              >
                <span className="flow-seg-min">{st.to - st.from}</span>
              </span>
            ))}
          </div>
        ))}
        {current != null && <span className="flow-now" style={{ left: `${(current / total) * 100}%` }} />}
      </div>

      <ul className="flow-legend">
        {spans.map((s) => (
          <li key={`${s.moment}-${s.from}`} className={`is-${s.moment.toLowerCase()}`}>
            <span className="flow-swatch" aria-hidden="true" />
            <strong>{MOMENT_LABEL[s.moment] ?? s.moment}</strong>
            {start ? (
              <span className="flow-clock">
                {at(s.from)}–{at(s.to)}
              </span>
            ) : null}
            <span>{s.to - s.from} min</span>
          </li>
        ))}
      </ul>

      {steps && (
        <ol className="flow-steps">
          {spans.flatMap((s) =>
            s.steps.map((st) => {
              const mode = workMode(st.activity.instructions)
              const nowHere = isNow(st.from, st.to)
              return (
                <li key={st.activity.id} className={nowHere ? 'flow-step is-now' : 'flow-step'}>
                  <span className="flow-time">{at(st.from)}</span>
                  <span className="flow-step-body">
                    <span className="flow-step-title">{st.activity.title ?? MOMENT_LABEL[s.moment]}</span>
                    <span className="flow-step-meta">
                      {MOMENT_LABEL[s.moment]} · {st.to - st.from} min
                      {mode && ` · ${mode}`}
                    </span>
                  </span>
                  {nowHere && <span className="flow-now-tag">Ahora</span>}
                </li>
              )
            }),
          )}
        </ol>
      )}
    </div>
  )
}
