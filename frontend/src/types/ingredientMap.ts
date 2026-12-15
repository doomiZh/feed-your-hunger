import type { IngredientStatus, SaleUnit } from './inventory.ts'

export type MapPoint = {
  latitud: number
  longitud: number
}

export type IngredientOffer = {
  comercioId: number
  precio: number
}

export type MapIngredient = {
  id: number
  nombre: string
  estado: IngredientStatus
  unidadVenta: SaleUnit
  comercios: IngredientOffer[]
}

export type ShopPrice = {
  ingredienteId: number
  nombre: string
  precio: number
  unidadVenta: SaleUnit
}

export type MapShop = {
  id: number
  numero: number
  nombre: string
  direccion: string
  logoUrl: string | null
  latitud: number
  longitud: number
  distanciaMetros: number
  fechaUltimaActualizacion: string | null
  reuneTodos: boolean
  precios: ShopPrice[]
}

export type IngredientMapData = {
  receta: { id: number; nombre: string }
  ubicacion: MapPoint
  radioKm: number
  radiosKm: number[]
  ingredientesLocalizables: number
  ingredientesLocalizados: number
  comerciosCompletos: number
  ingredientes: MapIngredient[]
  comercios: MapShop[]
}

export type ResidenceLocation = MapPoint & {
  municipio: string
}
