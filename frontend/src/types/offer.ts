import type { RecipeCard } from './catalog.ts'
import type { SaleUnit } from './inventory.ts'

export type OfferSort = 'TERMINA_ANTES' | 'PRECIO_DESC' | 'PRECIO_ASC'

export type OfferCard = {
  id: number
  ingrediente: { id: number; nombre: string }
  precioOfertado: number
  unidadVenta: SaleUnit
  fechaFin: string
  imagenUrl: string | null
  comercio: { id: number; nombre: string; logoUrl: string | null }
}

export type OfferPage = {
  ofertas: OfferCard[]
  orden: OfferSort
  total: number
  pagina: number
  tamanoPagina: number
}

export type OfferDetail = {
  id: number
  ingrediente: { id: number; nombre: string }
  precioOfertado: number
  unidadVenta: SaleUnit
  fechaFin: string
  imagenUrl: string | null
  comercio: {
    id: number
    nombre: string
    logoUrl: string | null
    direccion: string
  }
  recetas: RecipeCard[]
}
