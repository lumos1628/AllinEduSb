// La secuencia de una sesión puesta en el tiempo: momentos, pasos y minutos.
// Va aparte de ClassFlow.tsx para que ese archivo solo exporte componentes.
import type { SessionActivity } from '../services/api'

export const MOMENT_LABEL: Record<string, string> = {
  INICIO: 'Inicio',
  DESARROLLO: 'Desarrollo',
  CIERRE: 'Cierre',
  OTRO: 'Otros momentos',
}

export interface TimedStep {
  activity: SessionActivity
  // Minutos contados desde que empieza la clase
  from: number
  to: number
}

export interface MomentSpan {
  moment: string
  from: number
  to: number
  steps: TimedStep[]
}

// Ordena las actividades y le da a cada una su tramo de minutos. Sin minutos, el tramo mide 0.
export function timeline(activities: SessionActivity[]): { spans: MomentSpan[]; total: number } {
  const ordered = [...activities].sort((a, b) => a.order - b.order)
  const spans: MomentSpan[] = []
  let at = 0
  for (const activity of ordered) {
    const moment = activity.moment ?? 'OTRO'
    const step = { activity, from: at, to: at + (activity.minutes ?? 0) }
    at = step.to
    const last = spans[spans.length - 1]
    if (last && last.moment === moment) {
      last.steps.push(step)
      last.to = step.to
    } else {
      spans.push({ moment, from: step.from, to: step.to, steps: [step] })
    }
  }
  return { spans, total: at }
}

const plain = (s: string) =>
  s
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '')
    .toLowerCase()

const MODES: [RegExp, string][] = [
  [/\b(en|por) parejas\b/, 'En parejas'],
  [/\b(en|por) (pequenos )?(grupos|equipos)\b|\bgrupos de \w+/, 'En grupos'],
  [/\b(de forma|en forma|de manera) individual\b|\bindividualmente\b/, 'Individual'],
  [/\b(toda la clase|todo el salon|en plenaria|en asamblea|en circulo)\b/, 'Toda la clase'],
]

// Cómo se acomoda el aula en el paso, según lo primero que dice el texto. Es lo que el docente
// prepara con las carpetas antes de empezar.
export function workMode(text: string): string | null {
  const t = plain(text)
  let best: { at: number; label: string } | null = null
  for (const [pattern, label] of MODES) {
    const m = pattern.exec(t)
    if (m && (!best || m.index < best.at)) best = { at: m.index, label }
  }
  return best?.label ?? null
}

export function toMinutes(hhmm: string): number {
  const [h, m] = hhmm.split(':').map(Number)
  return h * 60 + (m || 0)
}

export function clock(minutes: number): string {
  const h = Math.floor(minutes / 60)
  const m = minutes % 60
  return `${h}:${String(m).padStart(2, '0')}`
}

export function isoDay(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
