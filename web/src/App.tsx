import { useEffect, useState } from 'react'
import Attendance from './components/Attendance'
import Home from './components/Home'
import UnitView from './components/UnitView'
import SessionView from './components/SessionView'
import ClosureView from './components/ClosureView'
import SlotView from './components/SlotView'
import ClassView from './components/ClassView'
import type { ClassInfo } from './components/ClassView'
import InstrumentView from './components/InstrumentView'
import Login from './components/Login'
import Wordmark from './components/Wordmark'
import ThemeToggle from './components/ThemeToggle'
import Titus from './components/Titus'
import Icon from './components/Icon'
import { Chumpi } from './components/Tocapu'
import { SESSION_EXPIRED_EVENT, loggedName, logout } from './services/api'
import type { Section } from './services/api'

// Pantallas de la app. Sin router: la navegación es corta y lineal. La sesión
// recuerda desde dónde se abrió (inicio o unidad) para volver ahí.
export type View =
  | { kind: 'home' }
  | { kind: 'attendance'; section: Section }
  | { kind: 'unit'; unitId: number; sectionId?: number }
  | { kind: 'session'; sessionId: number; back: View; backLabel: string }
  | { kind: 'slot'; section: Section; slotId: number; date: string }
  | { kind: 'class'; section: Section; info: ClassInfo; sessionId: number }
  | { kind: 'instrument'; section: Section; sessionId: number; back: View }
  | { kind: 'closure'; section: Section }

const HOME: View = { kind: 'home' }

// Lo que dice la pestaña del navegador en cada pantalla
const TITLE: Record<View['kind'], string> = {
  home: 'Tu escritorio',
  attendance: 'Asistencia',
  unit: 'Semanas de la unidad',
  session: 'La sesión',
  slot: 'Preparar la clase',
  class: 'La clase',
  instrument: 'El instrumento',
  closure: 'Cierre del bimestre',
}

// Identifica la pantalla para que el contenido entre de nuevo al cambiarla.
function viewKey(v: View): string {
  switch (v.kind) {
    case 'unit':
      return `unit-${v.unitId}`
    case 'session':
    case 'class':
    case 'instrument':
      return `${v.kind}-${v.sessionId}`
    case 'slot':
      return `slot-${v.slotId}-${v.date}`
    default:
      return v.kind
  }
}

// La pantalla actual vive también en history.state: así los botones de atrás y adelante
// del navegador (y el gesto de volver del celular) recorren las pantallas de la app, y
// recargar la página reabre la misma. Solo guarda datos planos, que el historial puede clonar.
function savedView(state: unknown): View | null {
  const view = (state as { view?: { kind?: unknown } } | null)?.view
  return view && typeof view.kind === 'string' && view.kind in TITLE ? (view as View) : null
}

export default function App() {
  const [token, setToken] = useState(() => localStorage.getItem('allinedu_token'))
  const [userName, setUserName] = useState(loggedName())
  const [view, setView] = useState<View>(() => savedView(window.history.state) ?? HOME)

  // Ir a otra pantalla agrega una entrada al historial. Con replace se reemplaza la actual,
  // para los cambios que no deben poder deshacerse con "atrás" (cerrar sesión, sesión vencida).
  function go(next: View, replace = false) {
    if (replace) window.history.replaceState({ view: next }, '')
    else if (next.kind === 'home' && view.kind === 'home') return
    else window.history.pushState({ view: next }, '')
    setView(next)
  }

  // La primera pantalla marca su entrada para que "atrás" desde otra vuelva a ella.
  useEffect(() => {
    window.history.replaceState({ view: savedView(window.history.state) ?? HOME }, '')
  }, [])

  // Atrás y adelante del navegador: solo se lee el estado de la entrada; no se agregan
  // entradas aquí, o el botón de atrás dejaría de avanzar hacia lo anterior.
  useEffect(() => {
    function handlePopState(event: PopStateEvent) {
      setView(savedView(event.state) ?? HOME)
    }
    window.addEventListener('popstate', handlePopState)
    return () => window.removeEventListener('popstate', handlePopState)
  }, [])

  // Si el backend invalida la sesión (401), la capa de servicios emite este
  // evento y aquí se vuelve al login sin recargar toda la página.
  useEffect(() => {
    function handleSessionExpired() {
      setToken(null)
      setUserName('')
      window.history.replaceState({ view: HOME }, '')
      setView(HOME)
    }
    window.addEventListener(SESSION_EXPIRED_EVENT, handleSessionExpired)
    return () => window.removeEventListener(SESSION_EXPIRED_EVENT, handleSessionExpired)
  }, [])

  // Cada pantalla nueva empieza arriba, no donde quedó el scroll de la anterior.
  useEffect(() => {
    window.scrollTo(0, 0)
  }, [view])

  useEffect(() => {
    document.title = token ? `${TITLE[view.kind]} · AllinEdu` : 'Entrar · AllinEdu'
  }, [view.kind, token])

  if (!token) {
    return (
      <div className="shell is-login">
        <header className="app-header is-static">
          <div className="app-header-bar">
            <Wordmark size={21} />
            <div className="header-actions">
              <ThemeToggle />
            </div>
          </div>
          <Chumpi className="header-chumpi" />
        </header>
        <main className="page">
          <Login
            onLogin={(name) => {
              setToken(localStorage.getItem('allinedu_token'))
              setUserName(name)
            }}
          />
        </main>
      </div>
    )
  }

  function handleLogout() {
    logout()
    setToken(null)
    setUserName('')
    go(HOME, true)
  }

  return (
    <div className="shell">
      <header className="app-header">
        <div className="app-header-bar">
          <button className="wordmark-home" onClick={() => go(HOME)} aria-label="Ir al inicio">
            <Wordmark size={21} />
          </button>
          <div className="header-actions">
            {userName && <span className="header-user">{userName}</span>}
            <ThemeToggle />
            <button type="button" className="header-exit" onClick={handleLogout}>
              <Icon name="exit" size={18} />
              <span className="header-exit-label">Salir</span>
            </button>
          </div>
        </div>
        <Chumpi className="header-chumpi" />
      </header>

      <main className="page view" key={viewKey(view)}>
        {view.kind === 'attendance' && <Attendance section={view.section} onBack={() => go(HOME)} />}
        {view.kind === 'unit' && (
          <UnitView
            unitId={view.unitId}
            sectionId={view.sectionId}
            onBack={() => go(HOME)}
            onOpenSession={(sessionId) => go({ kind: 'session', sessionId, back: view, backLabel: 'La unidad' })}
          />
        )}
        {view.kind === 'session' && (
          <SessionView sessionId={view.sessionId} backLabel={view.backLabel} onBack={() => go(view.back)} />
        )}
        {view.kind === 'slot' && (
          <SlotView
            section={view.section}
            slotId={view.slotId}
            date={view.date}
            onBack={() => go(HOME)}
            onReady={(sessionId, info) => go({ kind: 'class', section: view.section, info, sessionId })}
          />
        )}
        {view.kind === 'class' && (
          <ClassView
            section={view.section}
            info={view.info}
            sessionId={view.sessionId}
            onBack={() => go(HOME)}
            onOpenSession={() => go({ kind: 'session', sessionId: view.sessionId, back: view, backLabel: 'La clase' })}
            onOpenInstrument={() => go({ kind: 'instrument', section: view.section, sessionId: view.sessionId, back: view })}
            onRescheduled={() => go(HOME)}
            onOutcome={(outcome) => go({ ...view, info: { ...view.info, outcome } }, true)}
          />
        )}
        {view.kind === 'instrument' && (
          <InstrumentView section={view.section} sessionId={view.sessionId} onBack={() => go(view.back)} />
        )}
        {view.kind === 'closure' && <ClosureView section={view.section} onBack={() => go(HOME)} />}
        {view.kind === 'home' && (
          <Home
            userName={userName}
            onTakeAttendance={(section) => go({ kind: 'attendance', section })}
            onOpenUnit={(unitId, sectionId) => go({ kind: 'unit', unitId, sectionId })}
            onOpenClosure={(section) => go({ kind: 'closure', section })}
            onOpenClass={(section, info, sessionId) => go({ kind: 'class', section, info, sessionId })}
            onPrepareClass={(section, slotId, date) => go({ kind: 'slot', section, slotId, date })}
          />
        )}
      </main>

      <Titus view={view} />
    </div>
  )
}
