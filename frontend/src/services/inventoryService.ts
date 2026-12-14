import type {
  InventoryChange,
  InventoryFilter,
  InventoryPage,
  InventoryUpdate,
} from '../types/inventory.ts'
import { request } from './apiClient.ts'

const INVENTORY_PATH = '/shop/inventory'

export function getInventory(
  filter: InventoryFilter = {},
): Promise<InventoryPage> {
  const params = new URLSearchParams()
  if (filter.buscar) {
    params.set('buscar', filter.buscar)
  }
  if (filter.soloDisponibles) {
    params.set('soloDisponibles', 'true')
  }
  if (filter.pagina) {
    params.set('pagina', String(filter.pagina))
  }
  const query = params.toString()
  return request<InventoryPage>(
    query ? `${INVENTORY_PATH}?${query}` : INVENTORY_PATH,
  )
}

export function updateInventoryItem(
  ingredientId: number,
  change: InventoryChange,
): Promise<InventoryUpdate> {
  return request<InventoryUpdate>(`${INVENTORY_PATH}/${ingredientId}`, {
    method: 'PUT',
    body: change,
  })
}
