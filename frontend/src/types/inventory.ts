import type { ShopStatus } from './auth.ts'

export type SaleUnit =
  | 'KILOGRAMO'
  | 'GRAMO'
  | 'LITRO'
  | 'MILILITRO'
  | 'DOCENA'
  | 'UNIDAD'
  | 'MANOJO'
  | 'PAQUETE'

export type IngredientStatus = 'ACTIVO' | 'DESCONTINUADO'

export type InventoryItem = {
  id: number
  nombre: string
  unidad: SaleUnit
  estado: IngredientStatus
  disponible: boolean
  precio: number | null
  fechaActualizacion: string | null
  ofertaVigenteHasta: string | null
}

export type InventoryShop = {
  nombre: string
  estado: ShopStatus
  fechaUltimaActualizacion: string | null
}

export type InventoryPage = {
  comercio: InventoryShop
  ingredientes: InventoryItem[]
  total: number
  pagina: number
  tamanoPagina: number
}

export type InventoryFilter = {
  buscar?: string
  soloDisponibles?: boolean
  pagina?: number
}

export type InventoryChange = {
  disponible: boolean
  precio: number | null
}

export type InventoryUpdate = {
  ingrediente: InventoryItem
  fechaUltimaActualizacion: string
}
