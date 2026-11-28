import type { Session } from '../types/auth.ts'
import { ApiError, request } from './apiClient.ts'

export async function getCurrentSession(): Promise<Session | null> {
  try {
    return await request<Session>('/auth/me')
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      return null
    }
    throw error
  }
}
