import type {
  ClientRecipeStatus,
  RecipeDetail,
  RecipeRating,
  SavedCopy,
} from '../types/recipe.ts'
import { request } from './apiClient.ts'

export function getRecipe(id: number): Promise<RecipeDetail> {
  return request<RecipeDetail>(`/recipes/${id}`)
}

export function getClientRecipeStatus(id: number): Promise<ClientRecipeStatus> {
  return request<ClientRecipeStatus>(`/client/recipes/${id}`)
}

export function rateRecipe(
  id: number,
  puntuacion: number,
): Promise<RecipeRating> {
  return request<RecipeRating>(`/client/recipes/${id}/rating`, {
    method: 'PUT',
    body: { puntuacion },
  })
}

export function saveRecipe(id: number): Promise<SavedCopy> {
  return request<SavedCopy>(`/client/recipes/${id}/copy`, { method: 'POST' })
}
