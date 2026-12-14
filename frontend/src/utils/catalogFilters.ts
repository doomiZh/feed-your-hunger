import type {
  CategoryOption,
  ClientOrigin,
  Continent,
  RecipeQuery,
  RecipeSort,
} from '../types/catalog.ts'
import type { Country, Municipality } from '../types/geography.ts'
import { CONTINENT_LABELS, formatAmount } from './catalogFormat.ts'
import { parsePrice } from './inventoryFormat.ts'

export type FilterState = {
  opciones: CategoryOption[]
  continente: Continent | null
  pais: Country | null
  municipio: Municipality | null
  miResidencia: boolean
  miNacionalidad: boolean
  valoracionMin: number | null
  precioMin: string
  precioMax: string
  tiempoMax: number | null
}

export type ActiveFilter = {
  key: string
  label: string
  remove: (filters: FilterState) => FilterState
}

export const RATING_OPTIONS = [1, 2, 3, 4, 5]

export const TIME_OPTIONS = [15, 30, 45, 60, 90]

export const EMPTY_FILTERS: FilterState = {
  opciones: [],
  continente: null,
  pais: null,
  municipio: null,
  miResidencia: false,
  miNacionalidad: false,
  valoracionMin: null,
  precioMin: '',
  precioMax: '',
  tiempoMax: null,
}

function priceRange(filters: FilterState): {
  min: number | null
  max: number | null
} {
  const min = parsePrice(filters.precioMin)
  const max = parsePrice(filters.precioMax)
  return { min: min !== null && min > 0 ? min : null, max }
}

export function hasPriceFilter(filters: FilterState): boolean {
  const { min, max } = priceRange(filters)
  return min !== null || max !== null
}

function originCountries(
  filters: FilterState,
  origin: ClientOrigin | null,
): string[] {
  const codes: string[] = []
  if (filters.miResidencia && origin?.residencia) {
    codes.push(origin.residencia.codigo)
  }
  if (filters.miNacionalidad && origin?.nacionalidad) {
    codes.push(origin.nacionalidad.codigo)
  }
  if (filters.municipio === null && filters.pais !== null) {
    codes.push(filters.pais.codigo)
  }
  return [...new Set(codes)]
}

export function buildQuery(
  filters: FilterState,
  origin: ClientOrigin | null,
  buscar: string,
  orden: RecipeSort,
): RecipeQuery {
  const { min, max } = priceRange(filters)
  const countries = originCountries(filters, origin)
  const useContinent =
    filters.continente !== null &&
    filters.pais === null &&
    filters.municipio === null

  return {
    buscar: buscar.trim() || undefined,
    opcion: filters.opciones.map((option) => option.id),
    continente: useContinent ? (filters.continente ?? undefined) : undefined,
    pais: countries,
    municipio: filters.municipio?.id,
    valoracionMin: filters.valoracionMin ?? undefined,
    precioMin: min ?? undefined,
    precioMax: max ?? undefined,
    tiempoMax: filters.tiempoMax ?? undefined,
    orden,
  }
}

function priceLabel(filters: FilterState): string {
  const { min, max } = priceRange(filters)
  if (max === null) {
    return `Precio desde ${formatAmount(min ?? 0)}`
  }
  return `Precio ${formatAmount(min ?? 0)} – ${formatAmount(max)}`
}

function cascadeLabel(filters: FilterState): string | null {
  if (filters.municipio !== null) return filters.municipio.nombre
  if (filters.pais !== null) return filters.pais.nombre
  if (filters.continente !== null) return CONTINENT_LABELS[filters.continente]
  return null
}

export function activeFilters(
  filters: FilterState,
  origin: ClientOrigin | null,
): ActiveFilter[] {
  const result: ActiveFilter[] = []

  if (filters.miResidencia && origin?.residencia) {
    result.push({
      key: 'residencia',
      label: `Mi residencia: ${origin.residencia.nombre}`,
      remove: (current) => ({ ...current, miResidencia: false }),
    })
  }
  if (filters.miNacionalidad && origin?.nacionalidad) {
    result.push({
      key: 'nacionalidad',
      label: `Mi nacionalidad: ${origin.nacionalidad.nombre}`,
      remove: (current) => ({ ...current, miNacionalidad: false }),
    })
  }

  const cascade = cascadeLabel(filters)
  if (cascade !== null) {
    result.push({
      key: 'origen',
      label: cascade,
      remove: (current) => ({
        ...current,
        continente: null,
        pais: null,
        municipio: null,
      }),
    })
  }

  for (const option of filters.opciones) {
    result.push({
      key: `opcion-${option.id}`,
      label: option.nombre,
      remove: (current) => ({
        ...current,
        opciones: current.opciones.filter((item) => item.id !== option.id),
      }),
    })
  }

  if (filters.valoracionMin !== null) {
    result.push({
      key: 'valoracion',
      label: `Valoración ${filters.valoracionMin} o más`,
      remove: (current) => ({ ...current, valoracionMin: null }),
    })
  }

  if (hasPriceFilter(filters)) {
    result.push({
      key: 'precio',
      label: priceLabel(filters),
      remove: (current) => ({ ...current, precioMin: '', precioMax: '' }),
    })
  }

  if (filters.tiempoMax !== null) {
    result.push({
      key: 'tiempo',
      label: `Hasta ${filters.tiempoMax} min`,
      remove: (current) => ({ ...current, tiempoMax: null }),
    })
  }

  return result
}
