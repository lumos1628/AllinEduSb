import Icon from './Icon'

// Volver a la pantalla anterior. Dice a dónde vuelve, no solo «atrás».
export default function BackLink({ label, onClick }: { label: string; onClick: () => void }) {
  return (
    <button type="button" className="back-link" onClick={onClick}>
      <Icon name="back" size={18} />
      {label}
    </button>
  )
}
