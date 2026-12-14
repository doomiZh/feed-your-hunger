import type {
  Category,
  ClientOrigin,
  RecipeCountry,
  RecipePage,
  RecipeQuery,
} from '../types/catalog.ts'
import { request } from './apiClient.ts'

export function toSearchParams(query: RecipeQuery): URLSearchParams {
  const params = new URLSearchParams()
  if (query.buscar) params.set('buscar', query.buscar)
  query.opcion?.forEach((id) => params.append('opcion', String(id)))
  if (query.continente) params.set('continente', query.continente)
  query.pais?.forEach((code) => params.append('pais', code))
  if (query.municipio !== undefined) {
    params.set('municipio', String(query.municipio))
  }
  if (query.valoracionMin !== undefined) {
    params.set('valoracionMin', String(query.valoracionMin))
  }
  if (query.precioMin !== undefined) {
    params.set('precioMin', String(query.precioMin))
  }
  if (query.precioMax !== undefined) {
    params.set('precioMax', String(query.precioMax))
  }
  if (query.tiempoMax !== undefined) {
    params.set('tiempoMax', String(query.tiempoMax))
  }
  if (query.orden) params.set('orden', query.orden)
  return params
}

export function getRecipes(
  queryString: string,
  pagina = 0,
): Promise<RecipePage> {
  const params = new URLSearchParams(queryString)
  if (pagina > 0) {
    params.set('pagina', String(pagina))
  }
  const text = params.toString()
  return request<RecipePage>(text ? `/recipes?${text}` : '/recipes')
}

export function getRecipeCountries(): Promise<RecipeCountry[]> {
  return request<RecipeCountry[]>('/recipes/countries')
}

export function getCategories(): Promise<Category[]> {
  return request<Category[]>('/categories')
}

export function getClientOrigin(): Promise<ClientOrigin> {
  return request<ClientOrigin>('/client/origin')
}
