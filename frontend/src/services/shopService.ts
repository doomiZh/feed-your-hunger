import type {
  Coordinates,
  CreatedShop,
  NewShop,
  ShopChanges,
  ShopDetail,
  ShopFilter,
  ShopList,
} from '../types/shop.ts'
import { request } from './apiClient.ts'

const SHOPS_PATH = '/admin/shops'

export function getShops(filter: ShopFilter = {}): Promise<ShopList> {
  const params = new URLSearchParams()
  if (filter.estado) {
    params.set('estado', filter.estado)
  }
  if (filter.buscar) {
    params.set('buscar', filter.buscar)
  }
  const query = params.toString()
  return request<ShopList>(query ? `${SHOPS_PATH}?${query}` : SHOPS_PATH)
}

export function getShop(id: number): Promise<ShopDetail> {
  return request<ShopDetail>(`${SHOPS_PATH}/${id}`)
}

export function createShop(data: NewShop): Promise<CreatedShop> {
  return request<CreatedShop>(SHOPS_PATH, { method: 'POST', body: data })
}

export function updateShop(id: number, data: ShopChanges): Promise<ShopDetail> {
  return request<ShopDetail>(`${SHOPS_PATH}/${id}`, {
    method: 'PATCH',
    body: data,
  })
}

export function suspendShop(id: number): Promise<ShopDetail> {
  return request<ShopDetail>(`${SHOPS_PATH}/${id}/suspension`, {
    method: 'POST',
  })
}

export function reactivateShop(id: number): Promise<ShopDetail> {
  return request<ShopDetail>(`${SHOPS_PATH}/${id}/reactivation`, {
    method: 'POST',
  })
}

export function deactivateShop(id: number): Promise<ShopDetail> {
  return request<ShopDetail>(`${SHOPS_PATH}/${id}/deactivation`, {
    method: 'POST',
  })
}

export function uploadShopLogo(id: number, file: File): Promise<ShopDetail> {
  const body = new FormData()
  body.append('archivo', file)
  return request<ShopDetail>(`${SHOPS_PATH}/${id}/logo`, {
    method: 'POST',
    body,
  })
}

export function verifyAddress(direccion: string): Promise<Coordinates> {
  return request<Coordinates>('/admin/addresses/verification', {
    method: 'POST',
    body: { direccion },
  })
}
