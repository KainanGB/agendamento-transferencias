const currency = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

export function formatCurrency(value: number): string {
  return currency.format(value)
}

/** "2026-01-25" -> "25/01/2026", sem passar por Date (evita deslocamento de fuso). */
export function formatDate(isoDate: string): string {
  const [year, month, day] = isoDate.split('-')
  return `${day}/${month}/${year}`
}

// O formato en-CA é yyyy-mm-dd. O fuso é o mesmo do backend (app.time-zone).
const isoDay = new Intl.DateTimeFormat('en-CA', {
  timeZone: 'America/Sao_Paulo',
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
})

/** Data de hoje em São Paulo, em ISO (yyyy-mm-dd), qualquer que seja o fuso do navegador. */
export function todayIso(now: Date = new Date()): string {
  return isoDay.format(now)
}

export function isValidAccount(value: string): boolean {
  return /^\d{10}$/.test(value)
}

/** Dias corridos entre duas datas ISO (yyyy-mm-dd). */
export function daysBetween(fromIso: string, toIso: string): number {
  const toUtc = (iso: string) => {
    const [y, m, d] = iso.split('-').map(Number)
    return Date.UTC(y, m - 1, d)
  }
  return Math.round((toUtc(toIso) - toUtc(fromIso)) / 86_400_000)
}
