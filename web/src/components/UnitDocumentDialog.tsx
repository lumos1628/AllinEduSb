import { useEffect, useId, useLayoutEffect, useRef, useState } from 'react'
import type { CSSProperties, KeyboardEvent, ReactNode, RefObject } from 'react'
import { getUnitDocument } from '../services/api'
import type { UnitDocument, UnitDocumentCompetency } from '../services/api'
import { parseDate } from './fechas'
import Icon from './Icon'
import Loading from './Loading'
import Tocapu from './Tocapu'
import { threadOf } from './tejido'

// El documento de la unidad (USE_CASES.md UC-27): lo que la unidad dice que se aprende y
// cómo se evalúa, en el orden del documento que la docente ya conoce. Es de solo lectura.
// Las semanas de la unidad (cuándo se dicta cada sesión) son otra pantalla: UnitView.

interface Props {
  unitId: number
  label?: string
  className?: string
  // Lo que muestra el botón que lo abre, si no es el ícono con label (p. ej. una tarjeta entera).
  children?: ReactNode
}

const INSTRUMENT_TYPE: Record<string, string> = {
  ESCALA_VALORACION: 'Escala valorativa',
  LISTA_COTEJO: 'Lista de cotejo',
  RUBRICA: 'Rúbrica',
  REGISTRO: 'Registro',
  PORTAFOLIO: 'Portafolio',
}

function shortDate(iso: string): string {
  return new Intl.DateTimeFormat('es-PE', { day: 'numeric', month: 'short' }).format(parseDate(iso))
}

// «A», «A y C», «A, B y C»
function joinEs(items: string[]): string {
  return items.length < 2 ? (items[0] ?? '') : `${items.slice(0, -1).join(', ')} y ${items[items.length - 1]}`
}

function Empty({ children }: { children: string }) {
  return <p className="doc-empty">{children}</p>
}

function List({ items, empty }: { items: string[]; empty: string }) {
  return items.length ? (
    <ul className="doc-list">
      {items.map((t) => <li key={t}>{t}</li>)}
    </ul>
  ) : (
    <Empty>{empty}</Empty>
  )
}

function Info({ doc }: { doc: UnitDocument }) {
  const i = doc.info
  const rows: [string, string][] = [
    ['UGEL', i.ugel ?? ''],
    ['Institución educativa', i.institution],
    ['Nivel', i.level ?? ''],
    ['Grado y sección', [i.grade, i.sections.length ? `sección ${joinEs(i.sections)}` : ''].filter(Boolean).join(', ')],
    [i.directors.length > 1 ? 'Directores' : 'Dirección', joinEs(i.directors)],
    [i.subdirectors.length > 1 ? 'Subdirectores' : 'Subdirección', joinEs(i.subdirectors)],
    [i.teachers.length > 1 ? 'Docentes' : 'Docente', joinEs(i.teachers)],
    ['Duración', doc.startDate && doc.endDate ? `Del ${shortDate(doc.startDate)} al ${shortDate(doc.endDate)}` : ''],
  ]
  return (
    <dl className="unitdoc-info">
      {rows.map(([k, v]) => (
        <div key={k} className="unitdoc-info-row">
          <dt>{k}</dt>
          <dd>{v || <span className="doc-soft">Sin registrar</span>}</dd>
        </div>
      ))}
    </dl>
  )
}

// La primera pestaña cabe en una pantalla: los datos informativos en una franja y, debajo,
// la situación junto a los enfoques. En una hoja angosta (celular) va todo en una columna.
function UnitPart({ doc }: { doc: UnitDocument }) {
  return (
    <div className="unitdoc-ov">
      <section className="unitdoc-ov-info">
        <h3 className="unitdoc-ov-title">I. Datos informativos</h3>
        <Info doc={doc} />
      </section>

      <section className="unitdoc-ov-situation">
        <h3 className="unitdoc-ov-title">II. Situación significativa</h3>
        {doc.situation ? <p className="doc-text">{doc.situation}</p> : <Empty>Todavía no tiene situación significativa.</Empty>}
        {doc.guidingQuestion && (
          <div className="unitdoc-question">
            <p className="doc-field">Pregunta orientadora</p>
            <p className="unitdoc-question-text">{doc.guidingQuestion}</p>
          </div>
        )}
        {doc.purpose && (
          <>
            <p className="doc-field">Propósito de la unidad</p>
            <p className="doc-text">{doc.purpose}</p>
          </>
        )}
      </section>

      <section className="unitdoc-ov-approaches">
        <h3 className="unitdoc-ov-title">III. Enfoques transversales</h3>
        {doc.approaches.length ? (
          doc.approaches.map((a) => (
            <div key={a.name} className="unitdoc-approach">
              <p className="unitdoc-approach-name">{a.name}</p>
              <p className="unitdoc-approach-values">
                <span className="doc-soft">Valores:</span> {joinEs(a.values) || 'sin registrar'}
              </p>
              <List items={a.attitudes} empty="Sin actitudes registradas." />
            </div>
          ))
        ) : (
          <Empty>La unidad todavía no tiene enfoques transversales.</Empty>
        )}
      </section>
    </div>
  )
}

// «Escala valorativa · cuentas de la feria» ya dice su tipo; si el nombre no lo dice, se antepone.
function instrumentLabel(t: { name: string; type: string }): string {
  const type = INSTRUMENT_TYPE[t.type] ?? t.type
  return t.name.toLowerCase().startsWith(type.toLowerCase()) ? t.name : `${type} · ${t.name}`
}

// Una competencia en su hoja: a la izquierda lo que decidió la unidad (lo que llega a los
// borradores de sesión); a la derecha lo que pide el currículo. El estándar y los desempeños son
// el texto largo del CNEB: van plegados para que la hoja quepa en una pantalla.
function Competency({ c }: { c: UnitDocumentCompetency }) {
  return (
    <article className="hoja unitdoc-sheet unitdoc-comp">
      <h3 className="unitdoc-comp-name">{c.name}</h3>
      {c.purpose && <p className="unitdoc-comp-purpose">{c.purpose}</p>}

      <div className="unitdoc-comp-grid">
        <section>
          <h4 className="unitdoc-group">Cómo la evalúa esta unidad</h4>
          <div className="unitdoc-eval">
            <div>
              <p className="doc-field">Criterios de evaluación</p>
              {c.criteria.length ? (
                <ol className="doc-list">
                  {c.criteria.map((t) => <li key={t}>{t}</li>)}
                </ol>
              ) : (
                <Empty>La unidad todavía no tiene criterios para esta competencia.</Empty>
              )}
            </div>
            <div>
              <p className="doc-field">Evidencia</p>
              {c.evidence ? <p className="doc-text">{c.evidence}</p> : <Empty>Sin evidencia prevista.</Empty>}
              <p className="doc-field">Instrumento</p>
              {c.instruments.length ? (
                c.instruments.map((t) => <p key={t.name} className="doc-text">{instrumentLabel(t)}</p>)
              ) : (
                <Empty>Sin instrumento.</Empty>
              )}
            </div>
          </div>
        </section>

        <section>
          <h4 className="unitdoc-group">Capacidades que pide el currículo</h4>
          <List items={c.capacities} empty="Sin capacidades registradas." />
        </section>
      </div>

      {/* El texto largo del CNEB, plegado al pie y a todo el ancho: se abre si se necesita */}
      <div className="unitdoc-comp-more">
        {c.standard ? (
          <details className="unitdoc-more">
            <summary>Estándar del ciclo</summary>
            <p className="doc-text">{c.standard}</p>
          </details>
        ) : (
          <p className="doc-empty">Sin estándar registrado.</p>
        )}
        {c.performances.length ? (
          <details className="unitdoc-more">
            <summary>
              {c.performances.length} {c.performances.length === 1 ? 'desempeño' : 'desempeños'} del grado
            </summary>
            <List items={c.performances} empty="" />
          </details>
        ) : (
          <p className="doc-empty">Los desempeños del grado están pendientes de cargar del Programa Curricular.</p>
        )}
      </div>
    </article>
  )
}

// «3 criterios, lista de cotejo»: lo que ya decidió la unidad, a la vista en el índice.
function criteriaLine(c: UnitDocumentCompetency): string {
  const n = c.criteria.length
  if (n === 0) return 'Sin criterios todavía'
  const type = c.instruments[0] && (INSTRUMENT_TYPE[c.instruments[0].type] ?? c.instruments[0].type)
  return `${n} ${n === 1 ? 'criterio' : 'criterios'}${type ? `, ${type.toLowerCase()}` : ''}`
}

// Las flechas mueven el foco y la selección a la vez; Inicio y Fin van a los extremos.
function nextTab(key: string, selected: number, count: number, vertical = false): number | null {
  const last = count - 1
  if (key === 'ArrowRight' || (vertical && key === 'ArrowDown')) return selected === last ? 0 : selected + 1
  if (key === 'ArrowLeft' || (vertical && key === 'ArrowUp')) return selected === 0 ? last : selected - 1
  if (key === 'Home') return 0
  if (key === 'End') return last
  return null
}

// Los paneles ocultos usan hidden="until-found": Ctrl+F también encuentra lo que dicen. React solo
// sabe escribir hidden como booleano, así que el atributo se pone aquí, antes de pintar. Si la
// búsqueda abre un panel, su pestaña pasa a ser la elegida. Solo cuentan los paneles de este nivel.
function useFindablePanels(box: RefObject<HTMLDivElement | null>, selected: number, reveal: (i: number) => void, ready: unknown) {
  useLayoutEffect(() => {
    box.current?.querySelectorAll<HTMLElement>(':scope > [role="tabpanel"]').forEach((p, i) => {
      if (i === selected) p.removeAttribute('hidden')
      else p.setAttribute('hidden', 'until-found')
    })
  }, [box, selected, ready])

  useEffect(() => {
    const el = box.current
    if (!el) return
    function onMatch(e: Event) {
      const panels = [...el!.children]
      const i = panels.findIndex((p) => p.contains(e.target as Node))
      if (i >= 0) reveal(i)
    }
    el.addEventListener('beforematch', onMatch)
    return () => el.removeEventListener('beforematch', onMatch)
  }, [box, reveal, ready])
}

// Un área: sus competencias son pestañas de carpeta que cuelgan del hilo del área, en su tinte,
// y se leen de a una. La elegida es de papel y se une a la hoja, que usa todo el ancho.
function AreaPart({ name, competencies }: { name: string; competencies: UnitDocumentCompetency[] }) {
  const id = useId()
  const listRef = useRef<HTMLDivElement>(null)
  const panelsRef = useRef<HTMLDivElement>(null)
  const [picked, setPicked] = useState(0)
  const selected = Math.min(picked, competencies.length - 1)
  const thread = threadOf(name)
  useFindablePanels(panelsRef, selected, setPicked, competencies)

  // Si las pestañas no caben (celular), la elegida siempre queda a la vista. Solo se mueve la fila.
  useEffect(() => {
    const list = listRef.current
    const item = list?.children[selected] as HTMLElement | undefined
    if (!list || !item || list.scrollWidth <= list.clientWidth) return
    list.scrollTo({ left: item.offsetLeft - 16 })
  }, [selected])

  function onKey(e: KeyboardEvent<HTMLDivElement>) {
    const next = nextTab(e.key, selected, competencies.length)
    if (next === null) return
    e.preventDefault()
    setPicked(next)
    ;(listRef.current?.children[next] as HTMLElement | undefined)?.focus()
  }

  return (
    <div className="unitdoc-area" style={{ '--thread': `var(--dye-${thread.dye})` } as CSSProperties}>
      <p className="unitdoc-comptabs-label">
        <Tocapu motif={thread.motif} dye={thread.dye} weave="woven" size={16} />
        {competencies.length} {competencies.length === 1 ? 'competencia' : 'competencias'} de {name}
      </p>
      <div className="unitdoc-comptabs-row">
        <div ref={listRef} className="unitdoc-comptabs" role="tablist" aria-label={`Competencias de ${name}`} onKeyDown={onKey}>
          {competencies.map((c, i) => (
            <button
              key={c.id}
              type="button"
              role="tab"
              id={`${id}-comp-${i}`}
              aria-selected={i === selected}
              tabIndex={i === selected ? 0 : -1}
              className="unitdoc-comptab"
              onClick={() => setPicked(i)}
            >
              <span className="unitdoc-comptab-name">{c.name}</span>
              <span className="unitdoc-comptab-meta">{criteriaLine(c)}</span>
            </button>
          ))}
        </div>
      </div>

      <div ref={panelsRef} className="unitdoc-area-panels">
        {competencies.map((c, i) => (
          <div key={c.id} role="tabpanel" aria-labelledby={`${id}-comp-${i}`} tabIndex={i === selected ? 0 : undefined}>
            <Competency c={c} />
          </div>
        ))}
      </div>
    </div>
  )
}

export default function UnitDocumentDialog({
  unitId,
  label = 'Documento de la unidad',
  className = 'btn-quiet',
  children,
}: Props) {
  const dialogRef = useRef<HTMLDialogElement>(null)
  const tabsRef = useRef<HTMLDivElement>(null)
  const panelsRef = useRef<HTMLDivElement>(null)
  const id = useId()
  // Se carga al abrir, una vez por unidad: si la unidad cambia, lo cargado ya no sirve.
  const [loaded, setLoaded] = useState<{ unitId: number; doc: UnitDocument } | null>(null)
  const [error, setError] = useState('')
  const [picked, setPicked] = useState(0)
  const doc = loaded?.unitId === unitId ? loaded.doc : null

  function open() {
    dialogRef.current?.showModal()
    if (doc) return
    setError('')
    setPicked(0)
    getUnitDocument(unitId)
      .then((d) => setLoaded({ unitId, doc: d }))
      .catch((e) => setError(e instanceof Error ? e.message : 'No se pudo cargar el documento'))
  }

  const tabs = doc ? ['La unidad', ...doc.areas.map((a) => a.name ?? 'Competencias transversales')] : []
  const selected = Math.min(picked, Math.max(tabs.length - 1, 0))

  // Elegir una pestaña abre su panel desde arriba.
  function choose(i: number) {
    setPicked(i)
    panelsRef.current?.scrollTo({ top: 0 })
  }

  // La pestaña elegida siempre queda a la vista en la fila, sin mover la página.
  useEffect(() => {
    const tab = tabsRef.current?.children[selected] as HTMLElement | undefined
    tab?.scrollIntoView({ block: 'nearest', inline: 'nearest', container: 'nearest' } as ScrollIntoViewOptions)
  }, [selected])

  useFindablePanels(panelsRef, selected, setPicked, doc)

  // Sin animaciones ligadas al desplazamiento, el borde difuminado de la fila se marca a mano.
  useEffect(() => {
    const list = tabsRef.current
    if (!list || !doc || CSS.supports('animation-timeline', 'scroll()')) return
    const first = list.firstElementChild
    const last = list.lastElementChild
    if (!first || !last) return
    const observer = new IntersectionObserver(
      (entries) => {
        for (const { target, intersectionRatio } of entries) {
          list.classList.toggle(target === first ? 'more-start' : 'more-end', intersectionRatio < 1)
        }
      },
      { root: list, threshold: 1, rootMargin: '1px' },
    )
    observer.observe(first)
    observer.observe(last)
    return () => observer.disconnect()
  }, [doc])

  function onTabKey(e: KeyboardEvent<HTMLDivElement>) {
    const next = nextTab(e.key, selected, tabs.length)
    if (next === null) return
    e.preventDefault()
    choose(next)
    ;(tabsRef.current?.children[next] as HTMLElement | undefined)?.focus()
  }

  const titleId = `${id}-title`

  return (
    <>
      <button type="button" className={className} onClick={open}>
        {children ?? (
          <>
            <Icon name="doc" size={18} />
            {label}
          </>
        )}
      </button>

      {/* closedby="any": también se cierra tocando fuera. Donde no existe, Esc y el gesto de volver bastan. */}
      <dialog ref={dialogRef} className="unitdoc" aria-labelledby={titleId} {...({ closedby: 'any' } as Record<string, string>)}>
        <header className="unitdoc-head">
          <div className="unitdoc-head-text">
            <p className="home-label">Documento de la unidad</p>
            <h2 id={titleId} className="unitdoc-title">{doc?.title ?? 'Cargando la unidad…'}</h2>
          </div>
          <form method="dialog">
            <button className="unitdoc-close" aria-label="Cerrar el documento">
              <Icon name="close" size={22} />
            </button>
          </form>
        </header>

        {error && <p className="error unitdoc-pad">{error}</p>}
        {!doc && !error && (
          <div className="unitdoc-pad">
            <Loading label="Cargando el documento de la unidad…" layout="doc" hero={false} />
          </div>
        )}

        {doc && (
          <>
            <div ref={tabsRef} className="unitdoc-tabs" role="tablist" aria-label="Partes del documento" onKeyDown={onTabKey}>
              {tabs.map((t, i) => (
                <button
                  key={t}
                  type="button"
                  role="tab"
                  id={`${id}-tab-${i}`}
                  aria-selected={i === selected}
                  tabIndex={i === selected ? 0 : -1}
                  className="unitdoc-tab"
                  onClick={() => choose(i)}
                >
                  {t}
                </button>
              ))}
            </div>

            <div ref={panelsRef} className="unitdoc-panels">
              {tabs.map((t, i) => (
                <div
                  key={t}
                  role="tabpanel"
                  aria-labelledby={`${id}-tab-${i}`}
                  tabIndex={i === selected ? 0 : undefined}
                >
                  {i === 0 ? (
                    <article className="hoja unitdoc-sheet is-overview">
                      <UnitPart doc={doc} />
                    </article>
                  ) : (
                    <AreaPart name={t} competencies={doc.areas[i - 1].competencies} />
                  )}
                </div>
              ))}
            </div>
          </>
        )}
      </dialog>
    </>
  )
}
