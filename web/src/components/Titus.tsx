import { useEffect, useRef, useState } from 'react'
import type { View } from '../App'
import { AssistantUnavailableError, assistantMessage, assistantReset } from '../services/api'
import Icon from './Icon'
import { MASCOTA } from './mascota'

type Estado = 'idle' | 'saluda' | 'piensa' | 'celebra' | 'descansa'
type Mensaje = { de: 'docente' | 'titus'; texto: string }

const SALUDO = `¡Hola! Soy ${MASCOTA.nombre}. Pregúntame cómo usar esta pantalla o pídeme ideas para tu clase.`
const DESCANSA = 'Estoy descansando un momento. Lo demás de AllinEdu sigue funcionando.'

// Consejos locales, sin IA: explican cómo usar la pantalla actual. Si hay dos, se alternan.
const TIPS: Record<View['kind'], string[]> = {
  home: [
    'Toca una clase de tu semana para prepararla o pasar lista.',
    'El telar prepara borradores; tú los revisas y apruebas.',
  ],
  attendance: [
    'Marca a cada estudiante y guarda: el resumen queda listo.',
    'Si alguien llega tarde, usa Tardanza: cuenta como presente.',
  ],
  unit: [
    'El telar prepara borradores; tú los revisas y apruebas.',
    'Abre el documento de la unidad para ver qué se evalúa en cada área.',
  ],
  session: [
    'Revisa la sesión y apruébala cuando esté lista para tu clase.',
    'Si algo no encaja, edítalo a tu manera o pídeme una idea.',
  ],
  slot: [
    'Elige la sesión que toca y prepárala para esa fecha.',
    'Si la sesión aún es borrador, revísala antes de la clase.',
  ],
  class: [
    'Si la clase no se logró, márcalo: te propongo cómo reacomodar las siguientes.',
    'Marca «Sí, se logró» para que la unidad avance con tu clase.',
  ],
  instrument: [
    'Revisa los criterios y niveles antes de aplicarlo en clase.',
    'Imprímelo y úsalo durante la clase para registrar lo que observas.',
  ],
  closure: [
    'Completa la conclusión descriptiva de cada estudiante antes de cerrar.',
    'Revisa los niveles de logro y guarda cuando todo esté en orden.',
  ],
}

function TitusSvg() {
  return (
    <svg className="titus-svg" viewBox="0 0 64 64" aria-hidden="true" focusable="false">
      <g className="titus-cuerpo">
        <path d="M11 64c0-11 9-18 21-18s21 7 21 18z" fill="#c8913f" />
        <path d="M25 64c0-7 3-11 7-13 4 2 7 6 7 13z" fill="#f1e2c4" />
        <g className="titus-banda">
          <path d="M13 53c6 3 12 4 19 4s13-1 19-4v5c-6 3-13 4-19 4s-13-1-19-4z" fill="var(--dye-chilca)" />
          <rect x="23" y="54" width="4" height="4" fill="var(--dye-maiz)" />
          <rect x="30" y="54" width="4" height="4" fill="var(--dye-cochinilla)" />
          <rect x="37" y="54" width="4" height="4" fill="var(--dye-maiz)" />
        </g>
      </g>

      <g className="titus-oreja-izq">
        <path d="M19 24c-4-8-2-14 4-10l6 6z" fill="#c8913f" />
        <path d="M20 20c-2-4-1-7 2-5l3 4z" fill="#4a3424" />
      </g>
      <g className="titus-oreja-der">
        <path d="M45 24c4-8 2-14-4-10l-6 6z" fill="#c8913f" />
        <path d="M44 20c2-4 1-7-2-5l-3 4z" fill="#4a3424" />
      </g>

      <g className="titus-cabeza">
        <ellipse cx="32" cy="30" rx="18" ry="16" fill="#c8913f" />
        <path d="M32 17v5" stroke="#4a3424" strokeWidth="1.2" strokeLinecap="round" opacity=".45" />
        <path
          d="M20.5 23.5c1.8-1.4 4.5-1.4 6.3-.2M37.2 23.3c1.8-1.2 4.5-1.2 6.3.2"
          stroke="#4a3424"
          strokeWidth="1.6"
          strokeLinecap="round"
          fill="none"
        />
        <g className="titus-ojos">
          <ellipse cx="25" cy="29" rx="3.4" ry="4" fill="#f2b84b" />
          <ellipse cx="39" cy="29" rx="3.4" ry="4" fill="#f2b84b" />
          <ellipse cx="25" cy="29" rx="1.3" ry="2.6" fill="#4a3424" />
          <ellipse cx="39" cy="29" rx="1.3" ry="2.6" fill="#4a3424" />
          <circle cx="24" cy="27.5" r=".8" fill="#fff" opacity=".85" />
          <circle cx="38" cy="27.5" r=".8" fill="#fff" opacity=".85" />
        </g>
        <g className="titus-ojos-cerrados">
          <path
            d="M21 29c1.5 1.5 4 1.5 5.5 0M37.5 29c1.5 1.5 4 1.5 5.5 0"
            stroke="#4a3424"
            strokeWidth="1.6"
            strokeLinecap="round"
            fill="none"
          />
        </g>
        <path d="M17 34l3 .6M18 38l3-.6M47 34l-3 .6M46 38l-3-.6" stroke="#4a3424" strokeWidth="1" strokeLinecap="round" opacity=".5" />
        <ellipse cx="32" cy="38" rx="11" ry="7.5" fill="#f1e2c4" />
        <path d="M29.5 35h5l-2.5 3z" fill="#4a3424" />
        <path
          d="M32 38v3M32 41c-1.2 1.5-3 1.5-3.8.5M32 41c1.2 1.5 3 1.5 3.8.5"
          stroke="#4a3424"
          strokeWidth="1.2"
          strokeLinecap="round"
          fill="none"
        />
      </g>

      <g className="titus-pata">
        <ellipse cx="49" cy="52" rx="5" ry="4" fill="#f1e2c4" />
        <path d="M46.5 49.5v-2M49 49v-2.5M51.5 49.5v-2" stroke="#4a3424" strokeWidth=".8" strokeLinecap="round" />
      </g>

      <g className="titus-puntos">
        <circle cx="45" cy="15" r="1.6" fill="var(--primary)" />
        <circle cx="50" cy="15" r="1.6" fill="var(--primary)" />
        <circle cx="55" cy="15" r="1.6" fill="var(--primary)" />
      </g>

      <g className="titus-zzz">
        <text x="44" y="19" fontSize="9" fill="var(--accent-text)">
          z
        </text>
        <text x="52" y="12" fontSize="6" fill="var(--accent-text)">
          z
        </text>
      </g>
    </svg>
  )
}

export default function Titus({ view }: { view: View }) {
  const [abierto, setAbierto] = useState(false)
  const [mensajes, setMensajes] = useState<Mensaje[]>([])
  const [texto, setTexto] = useState('')
  const [esperando, setEsperando] = useState(false)
  const [estado, setEstado] = useState<Estado>('idle')
  const [tip, setTip] = useState<string | null>(null)

  const botonRef = useRef<HTMLButtonElement>(null)
  const campoRef = useRef<HTMLTextAreaElement>(null)
  const rotacion = useRef<Record<string, number>>({})

  // Consejo local al cambiar de pantalla: dura 6 s y se alterna si hay dos.
  useEffect(() => {
    const tips = TIPS[view.kind]
    const i = rotacion.current[view.kind] ?? 0
    rotacion.current[view.kind] = i + 1
    const show = window.setTimeout(() => setTip(tips[i % tips.length]), 0)
    const hide = window.setTimeout(() => setTip(null), 6000)
    return () => {
      window.clearTimeout(show)
      window.clearTimeout(hide)
    }
  }, [view.kind])

  // Saluda y celebra son gestos cortos: vuelven solos a idle.
  useEffect(() => {
    if (estado !== 'saluda' && estado !== 'celebra') return
    const timer = window.setTimeout(() => setEstado('idle'), 1100)
    return () => window.clearTimeout(timer)
  }, [estado])

  useEffect(() => {
    if (abierto) campoRef.current?.focus()
  }, [abierto])

  useEffect(() => {
    if (!abierto) return
    function onKey(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        event.preventDefault()
        cerrar()
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [abierto])

  function abrir() {
    setAbierto(true)
    setTip(null)
    setEstado('saluda')
    if (mensajes.length === 0) setMensajes([{ de: 'titus', texto: SALUDO }])
  }

  function cerrar() {
    setAbierto(false)
    setTip(null)
    setEstado('idle')
    botonRef.current?.focus()
  }

  async function enviar() {
    const limpio = texto.trim()
    if (!limpio || esperando) return

    setMensajes((prev) => [...prev, { de: 'docente', texto: limpio }])
    setTexto('')
    setEsperando(true)
    setEstado('piensa')

    try {
      const respuesta = await assistantMessage(limpio, view.kind)
      setMensajes((prev) => [...prev, { de: 'titus', texto: respuesta }])
      setEstado('celebra')
    } catch (e) {
      if (e instanceof AssistantUnavailableError) {
        setMensajes((prev) => [...prev, { de: 'titus', texto: DESCANSA }])
        setEstado('descansa')
      } else {
        setMensajes((prev) => [...prev, { de: 'titus', texto: 'No pude responder. Revisa tu conexión e inténtalo de nuevo.' }])
        setEstado('idle')
      }
    } finally {
      setEsperando(false)
    }
  }

  async function nuevaConversacion() {
    setMensajes([{ de: 'titus', texto: SALUDO }])
    setTexto('')
    setEstado('saluda')
    try {
      await assistantReset()
    } catch {
      // La conversación local ya se limpió; si el reinicio falla, se vuelve a intentar al siguiente.
    }
  }

  return (
    <div className={`titus is-${estado}`}>
      {tip && !abierto && (
        <button type="button" className="titus-tip" onClick={() => setTip(null)} aria-live="polite">
          {tip}
        </button>
      )}

      {abierto && (
        <div className="titus-panel" role="dialog" aria-label={`Chat con ${MASCOTA.nombre}`}>
          <header className="titus-head">
            <span className="titus-title">{MASCOTA.nombre}</span>
            <div className="titus-head-actions">
              <button
                type="button"
                className="titus-new"
                onClick={() => void nuevaConversacion()}
                disabled={esperando}
              >
                Nueva conversación
              </button>
              <button type="button" className="titus-close" onClick={cerrar} aria-label="Cerrar el chat">
                <Icon name="close" size={18} />
              </button>
            </div>
          </header>

          <div className="titus-messages" role="log" aria-live="polite" aria-busy={esperando}>
            {mensajes.map((mensaje, i) => (
              <p
                key={i}
                className={mensaje.de === 'docente' ? 'titus-msg is-docente' : 'titus-msg is-titus'}
              >
                {mensaje.texto}
              </p>
            ))}
          </div>

          <div className="titus-compose">
            <textarea
              ref={campoRef}
              value={texto}
              onChange={(e) => setTexto(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === 'Enter' && !e.shiftKey && !e.nativeEvent.isComposing) {
                  e.preventDefault()
                  void enviar()
                }
              }}
              maxLength={1000}
              rows={2}
              placeholder="Escribe tu mensaje…"
              aria-label="Tu mensaje para Titus"
            />
            <div className="titus-compose-row">
              <span className="titus-count">{texto.length}/1000</span>
              <button
                type="button"
                className="home-take titus-send"
                onClick={() => void enviar()}
                disabled={!texto.trim() || esperando}
              >
                Enviar
              </button>
            </div>
          </div>

          <p className="titus-foot">{MASCOTA.nombre} aconseja; tú decides. No escribas nombres de estudiantes.</p>
        </div>
      )}

      <button
        ref={botonRef}
        type="button"
        className="titus-button"
        onClick={() => (abierto ? cerrar() : abrir())}
        aria-label={`Hablar con ${MASCOTA.nombre}`}
        aria-expanded={abierto}
      >
        <TitusSvg />
      </button>
    </div>
  )
}
