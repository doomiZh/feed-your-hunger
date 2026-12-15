import type {
  IngredientMapData,
  MapPoint,
  ResidenceLocation,
} from '../types/ingredientMap.ts'
import { request } from './apiClient.ts'
import { getCurrentSession } from './authService.ts'

export function getNearbyShops(
  recipeId: number,
  point: MapPoint,
  radioKm?: number,
): Promise<IngredientMapData> {
  const params = new URLSearchParams({
    latitud: String(point.latitud),
    longitud: String(point.longitud),
  })
  if (radioKm !== undefined) params.set('radioKm', String(radioKm))
  return request<IngredientMapData>(`/recipes/${recipeId}/shops?${params}`)
}

export async function getClientResidence(): Promise<ResidenceLocation | null> {
  const residence = await request<ResidenceLocation | undefined>(
    '/client/residence',
  )
  return residence ?? null
}

export async function searchLocation(direccion: string): Promise<MapPoint> {
  await getCurrentSession()
  return request<MapPoint>('/locations/search', {
    method: 'POST',
    body: { direccion },
  })
}
