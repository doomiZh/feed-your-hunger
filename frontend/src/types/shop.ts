import type { ShopStatus } from './auth.ts'

export type ShopSummary = {
  id: number
  nombre: string
  direccion: string
  estado: ShopStatus
  fechaUltimaActualizacion: string | null
  logoUrl: string | null
}

export type ShopDetail = ShopSummary & {
  correo: string
  latitud: number | null
  longitud: number | null
}

export type ShopList = {
  comercios: ShopSummary[]
  activosYSuspendidos: number
  dadosDeBaja: number
}

export type ShopFilter = {
  estado?: ShopStatus
  buscar?: string
}

export type NewShop = {
  correo: string
  nombre: string
  direccion: string
}

export type ShopChanges = {
  nombre: string
  direccion: string
}

export type CreatedShop = {
  id: number
  nombre: string
  correo: string
  contrasenaGenerada: string
}

export type Coordinates = {
  latitud: number
  longitud: number
}
