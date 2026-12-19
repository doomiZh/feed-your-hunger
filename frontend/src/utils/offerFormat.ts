import type { SaleUnit } from '../types/inventory.ts'
import type { OfferSort } from '../types/offer.ts'
import { formatDay, unitLabel } from './inventoryFormat.ts'

const PRICE_FORMAT = new Intl.NumberFormat('es-ES', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
  useGrouping: false,
})

export const OFFER_SORTS: { value: OfferSort; label: string }[] = [
  { value: 'TERMINA_ANTES', label: 'Termina antes' },
  { value: 'PRECIO_DESC', label: 'Precio: de más alto a más bajo' },
  { value: 'PRECIO_ASC', label: 'Precio: de más bajo a más alto' },
]

export function formatOfferPrice(price: number): string {
  return `${PRICE_FORMAT.format(price)} €`
}

export function formatOfferUnit(unit: SaleUnit): string {
  return `/ ${unitLabel(unit)}`
}

export function formatOfferEnd(date: string): string {
  return `Hasta el ${formatDay(date)}`
}
