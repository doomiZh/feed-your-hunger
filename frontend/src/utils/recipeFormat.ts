import type { RecipeIngredient, RecipeUnit } from '../types/recipe.ts'

const QUANTITY_FORMAT = new Intl.NumberFormat('es-ES', {
  maximumFractionDigits: 2,
  useGrouping: false,
})

const UNIT_LABELS: Record<Exclude<RecipeUnit, 'AL_GUSTO'>, [string, string]> = {
  GRAMO: ['g', 'g'],
  KILOGRAMO: ['kg', 'kg'],
  MILILITRO: ['ml', 'ml'],
  LITRO: ['l', 'l'],
  UNIDAD: ['unidad', 'unidades'],
  CUCHARADA: ['cucharada', 'cucharadas'],
  CUCHARADITA: ['cucharadita', 'cucharaditas'],
  TAZA: ['taza', 'tazas'],
  PIZCA: ['pizca', 'pizcas'],
}

export function formatQuantity(ingredient: RecipeIngredient): string | null {
  if (ingredient.unidad === 'AL_GUSTO' || ingredient.cantidad === null) {
    return null
  }
  const [singular, plural] = UNIT_LABELS[ingredient.unidad]
  const unit = ingredient.cantidad === 1 ? singular : plural
  return `${QUANTITY_FORMAT.format(ingredient.cantidad)} ${unit}`
}

export function formatServings(servings: number): string {
  return servings === 1 ? '1 ración' : `${servings} raciones`
}

export function formatRatingCount(count: number): string {
  return count === 1 ? '1 valoración' : `${count} valoraciones`
}

export function splitSteps(procedure: string): string[] {
  const lines = procedure
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter(Boolean)
  if (lines.length > 1) {
    return lines
  }
  return procedure
    .trim()
    .split(/(?<=[.!?])\s+(?=\p{Lu})/u)
    .map((step) => step.trim())
    .filter(Boolean)
}
