import type { Continent } from '../types/catalog.ts'

export const CONTINENT_LABELS: Record<Continent, string> = {
  AFRICA: 'África',
  AMERICA_DEL_NORTE: 'América del Norte',
  AMERICA_CENTRAL: 'América Central',
  AMERICA_DEL_SUR: 'América del Sur',
  ASIA: 'Asia',
  EUROPA: 'Europa',
  OCEANIA: 'Oceanía',
}

export const CONTINENT_ORDER: Continent[] = [
  'AFRICA',
  'AMERICA_DEL_NORTE',
  'AMERICA_CENTRAL',
  'AMERICA_DEL_SUR',
  'ASIA',
  'EUROPA',
  'OCEANIA',
]

const RATING_FORMAT = new Intl.NumberFormat('es-ES', {
  minimumFractionDigits: 1,
  maximumFractionDigits: 1,
})

const COST_FORMAT = new Intl.NumberFormat('es-ES', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
  useGrouping: false,
})

const AMOUNT_FORMAT = new Intl.NumberFormat('es-ES', {
  minimumFractionDigits: 0,
  maximumFractionDigits: 2,
  useGrouping: false,
})

export function formatRating(value: number): string {
  return RATING_FORMAT.format(value)
}

export function formatCost(value: number): string {
  return `${COST_FORMAT.format(value)} €`
}

export function formatAmount(value: number): string {
  return `${AMOUNT_FORMAT.format(value)} €`
}
