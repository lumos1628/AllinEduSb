// Mientras llega la respuesta: la silueta de la pantalla que viene, para que nada
// salte de lugar al cargar. El texto queda para lectores de pantalla.

type Layout = 'desk' | 'doc' | 'roll' | 'rows'

const Line = ({ w, className = 'sk-line' }: { w: string; className?: string }) => (
  <span className={`sk ${className}`} style={{ width: w }} />
)

function Rows({ count }: { count: number }) {
  return (
    <div className="sk-rows">
      {Array.from({ length: count }, (_, i) => (
        <div key={i} className="sk-row">
          <span className="sk sk-knot" />
          <span className="sk-row-text">
            <Line w={`${58 - (i % 3) * 9}%`} />
            <Line w={`${36 + (i % 2) * 8}%`} className="sk-line sk-thin" />
          </span>
        </div>
      ))}
    </div>
  )
}

export default function Loading({ label, layout = 'desk', hero = true }: { label: string; layout?: Layout; hero?: boolean }) {
  return (
    <div className="skeleton" role="status">
      <span className="sr-only">{label}</span>
      <div aria-hidden="true">
        {hero && (
          <div className="sk-hero">
            <Line w="34%" />
            <Line w="62%" className="sk-title" />
          </div>
        )}
        {layout === 'rows' ? (
          <Rows count={3} />
        ) : layout === 'doc' ? (
          <>
            <div className="sk-toolbar">
              <Line w="140px" className="sk-button" />
              <Line w="140px" className="sk-button" />
            </div>
            <div className="sk-paper">
              <Line w="46%" className="sk-heading" />
              {['92%', '86%', '74%', '88%', '52%'].map((w, i) => (
                <Line key={i} w={w} />
              ))}
            </div>
          </>
        ) : (
          <div className="sk-cols">
            <Rows count={layout === 'roll' ? 7 : 4} />
            <div className="sk-panel">
              <Line w="40%" className="sk-line sk-thin" />
              <Line w="76%" className="sk-heading" />
              <Line w="92%" />
              <Line w="84%" />
              <Line w="60%" />
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
