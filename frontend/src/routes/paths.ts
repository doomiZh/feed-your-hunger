import type { Role } from '../types/auth.ts'

export const RETURN_PARAM = 'return'

const AUTH_PATHS = ['/login', '/register', '/forgot-password']

const HOME_PATH_BY_ROLE: Record<Role, string> = {
  CLIENTE: '/',
  COMERCIO: '/shop/inventory',
  ADMINISTRADOR: '/admin/shops',
}

export function getHomePath(role: Role): string {
  return HOME_PATH_BY_ROLE[role]
}

export function getSafeReturnPath(value: string | null): string | null {
  if (value === null || !value.startsWith('/')) return null

  const url = new URL(value, window.location.origin)
  if (url.origin !== window.location.origin) return null
  if (AUTH_PATHS.includes(url.pathname)) return null

  return url.pathname + url.search + url.hash
}

export function getPostLoginPath(
  role: Role,
  returnPath: string | null,
): string {
  if (role === 'CLIENTE') {
    return getSafeReturnPath(returnPath) ?? getHomePath(role)
  }
  return getHomePath(role)
}

export function buildAuthPath(authPath: string, returnPath: string): string {
  const safePath = getSafeReturnPath(returnPath)
  if (safePath === null) return authPath
  return `${authPath}?${RETURN_PARAM}=${encodeURIComponent(safePath)}`
}
