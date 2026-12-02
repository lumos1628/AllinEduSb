// Fechas del calendario escolar. Las de la API llegan como "2026-11-09" y se leen en hora
// local, no en UTC: así no se corren un día.

export function parseDate(iso: string): Date {
  const [y, m, d] = iso.split('-').map(Number)
  return new Date(y, m - 1, d)
}

export function isoDate(d: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

export function addDays(iso: string, days: number): string {
  const d = parseDate(iso)
  d.setDate(d.getDate() + days)
  return isoDate(d)
}

// El lunes de la semana que contiene la fecha.
export function mondayOf(iso: string): string {
  const day = parseDate(iso).getDay()
  return addDays(iso, day === 0 ? -6 : 1 - day)
}

// Los lunes de las semanas que cubre el rango, de la primera a la última.
export function weekStarts(from: string, to: string, max: number): string[] {
  const starts: string[] = []
  for (let monday = mondayOf(from); monday <= to && starts.length < max; monday = addDays(monday, 7)) {
    starts.push(monday)
  }
  return starts
}

// "9 al 13 de noviembre", con los dos meses si la semana los cruza.
export function weekRange(monday: string): string {
  const from = parseDate(monday)
  const to = parseDate(addDays(monday, 4))
  const month = (d: Date) => new Intl.DateTimeFormat('es-PE', { month: 'long' }).format(d).toLowerCase()
  return from.getMonth() === to.getMonth()
    ? `${from.getDate()} al ${to.getDate()} de ${month(to)}`
    : `${from.getDate()} de ${month(from)} al ${to.getDate()} de ${month(to)}`
}
