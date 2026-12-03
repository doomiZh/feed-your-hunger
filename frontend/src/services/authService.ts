import type { RegisterData, Session } from '../types/auth.ts'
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

export async function login(
  correo: string,
  contrasena: string,
): Promise<Session> {
  await getCurrentSession()
  return request<Session>('/auth/login', {
    method: 'POST',
    body: { correo, contrasena },
  })
}

export async function register(data: RegisterData): Promise<Session> {
  await getCurrentSession()
  return request<Session>('/auth/register', {
    method: 'POST',
    body: data,
  })
}

export async function logout(): Promise<void> {
  await request<void>('/auth/logout', { method: 'POST' })
}

export async function renewSession(): Promise<void> {
  await request<void>('/auth/renew', { method: 'POST' })
}
