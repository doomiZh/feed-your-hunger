import type { Country } from './geography.ts'

export type Continent =
  | 'AFRICA'
  | 'AMERICA_DEL_NORTE'
  | 'AMERICA_CENTRAL'
  | 'AMERICA_DEL_SUR'
  | 'ASIA'
  | 'EUROPA'
  | 'OCEANIA'

export type RecipeSort = 'TENDENCIA'

export type FilterCombination = 'ALGUNA' | 'TODAS'

export type RecipeCard = {
  id: number
  nombre: string
  descripcionCorta: string | null
  imagenUrl: string | null
  tiempoPreparacionMin: number | null
  valoracionPromedio: number | null
  numeroValoraciones: number
  costoEstimado: number | null
  pais: Country
}

export type RecipePage = {
  recetas: RecipeCard[]
  total: number
  pagina: number
  tamanoPagina: number
}

export type RecipeCountry = Country & {
  continente: Continent
}

export type CategoryOption = {
  id: number
  nombre: string
}

export type Category = {
  id: number
  nombre: string
  combinacion: FilterCombination
  opciones: CategoryOption[]
}

export type ClientOrigin = {
  residencia: Country | null
  nacionalidad: Country | null
}

export type RecipeQuery = {
  buscar?: string
  opcion?: number[]
  continente?: Continent
  pais?: string[]
  municipio?: number
  valoracionMin?: number
  precioMin?: number
  precioMax?: number
  tiempoMax?: number
  orden?: RecipeSort
}
