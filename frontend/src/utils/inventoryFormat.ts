import type { SaleUnit } from '../types/inventory.ts'

const UNIT_LABELS: Record<SaleUnit, string> = {
  KILOGRAMO: 'kg',
  GRAMO: 'g',
  LITRO: 'litro',
  MILILITRO: 'ml',
  DOCENA: 'docena',
  UNIDAD: 'unidad',
  MANOJO: 'manojo',
  PAQUETE: 'paquete',
}

const DATE_FORMAT = new Intl.DateTimeFormat('es-ES', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
})

const PRICE_FORMAT = new Intl.NumberFormat('es-ES', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
  useGrouping: false,
})

export const PRICE_PATTERN = /^\d{0,6}([.,]\d{0,2})?$/

export function unitLabel(unit: SaleUnit): string {
  return UNIT_LABELS[unit]
}

export function formatDateTime(value: string): string {
  return DATE_FORMAT.format(new Date(value))
}

export function formatDay(value: string): string {
  const [year, month, day] = value.split('-')
  return `${day}/${month}/${year}`
}

export function toPriceText(price: number | null): string {
  return price === null ? '' : PRICE_FORMAT.format(price)
}

export function parsePrice(text: string): number | null {
  const normalized = text.trim().replace(',', '.')
  if (normalized === '' || normalized === '.') {
    return null
  }
  const value = Number(normalized)
  return Number.isFinite(value) ? value : null
}
