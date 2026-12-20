import type { OfferDetail, OfferPage, OfferSort } from '../types/offer.ts'
import { request } from './apiClient.ts'

export function getOffers(orden: OfferSort, pagina = 0): Promise<OfferPage> {
  const params = new URLSearchParams({ orden })
  if (pagina > 0) {
    params.set('pagina', String(pagina))
  }
  return request<OfferPage>(`/offers?${params.toString()}`)
}

export function getOffer(id: number): Promise<OfferDetail> {
  return request<OfferDetail>(`/offers/${id}`)
}
