import type { RecipeCard } from './catalog.ts'
import type { Country, Municipality } from './geography.ts'
import type { IngredientStatus } from './inventory.ts'

export type RecipeUnit =
  | 'GRAMO'
  | 'KILOGRAMO'
  | 'MILILITRO'
  | 'LITRO'
  | 'UNIDAD'
  | 'CUCHARADA'
  | 'CUCHARADITA'
  | 'TAZA'
  | 'PIZCA'
  | 'AL_GUSTO'

export type RecipeIngredient = {
  id: number
  nombre: string
  cantidad: number | null
  unidad: RecipeUnit
  estado: IngredientStatus
}

export type RecipeCategory = {
  id: number
  nombre: string
  opciones: { id: number; nombre: string }[]
}

export type RecipeDetail = {
  id: number
  nombre: string
  descripcionCorta: string | null
  imagenUrl: string | null
  raciones: number | null
  tiempoPreparacionMin: number | null
  procedimiento: string
  pais: Country
  municipio: Municipality | null
  valoracionPromedio: number | null
  numeroValoraciones: number
  costoEstimado: number | null
  ingredientes: RecipeIngredient[]
  categorias: RecipeCategory[]
  similares: RecipeCard[]
}

export type ClientRecipeStatus = {
  valoracion: number | null
  copiaId: number | null
}

export type RecipeRating = {
  puntuacion: number
  valoracionPromedio: number
  numeroValoraciones: number
}

export type SavedCopy = {
  copiaId: number
  creada: boolean
}
