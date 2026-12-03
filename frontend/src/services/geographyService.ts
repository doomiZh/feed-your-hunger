import type { Country, Municipality } from '../types/geography.ts'
import { request } from './apiClient.ts'

export function getCountries(): Promise<Country[]> {
  return request<Country[]>('/countries')
}

export function getMunicipalities(
  countryCode: string,
): Promise<Municipality[]> {
  return request<Municipality[]>(
    `/countries/${encodeURIComponent(countryCode)}/municipalities`,
  )
}
