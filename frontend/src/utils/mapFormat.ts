import type { SaleUnit } from '../types/inventory.ts'
import { formatDateTime, unitLabel } from './inventoryFormat.ts'

const PRICE_FORMAT = new Intl.NumberFormat('es-ES', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
  useGrouping: false,
})

const KM_FORMAT = new Intl.NumberFormat('es-ES', {
  maximumFractionDigits: 1,
})

export function formatUnitPrice(price: number, unit: SaleUnit): string {
  return `${PRICE_FORMAT.format(price)} € / ${unitLabel(unit)}`
}

export function formatDistance(meters: number): string {
  if (meters < 1000) {
    return `${Math.round(meters / 10) * 10} m`
  }
  return `${KM_FORMAT.format(meters / 1000)} km`
}

export function formatUpdated(value: string | null): string {
  return value === null
    ? 'Sin actualizar'
    : `Actualizado el ${formatDateTime(value)}`
}

export function formatShopCount(count: number): string {
  return count === 1 ? '1 comercio' : `${count} comercios`
}

export function formatLocatedSummary(
  located: number,
  total: number,
  radiusKm: number,
): string {
  if (located === 0) {
    return `ninguno localizado en ${radiusKm} km`
  }
  return `${located} de ${total} localizados en ${radiusKm} km`
}

export function formatCompleteShops(shops: number, locatable: number): string {
  const ingredients =
    locatable === 1
      ? 'el ingrediente localizable'
      : `los ${locatable} ingredientes localizables`
  return shops === 1
    ? `1 comercio reúne ${ingredients}`
    : `${shops} comercios reúnen ${ingredients}`
}

export function formatGathersAll(locatable: number): string {
  return locatable === 1
    ? 'Tiene el ingrediente localizable'
    : `Reúne los ${locatable} ingredientes localizables`
}
