const configuredUrl: string | undefined = import.meta.env.VITE_API_BASE_URL

if (!configuredUrl) {
  throw new Error('Falta la variable VITE_API_BASE_URL en frontend/.env')
}

const API_URL: string = configuredUrl

const CSRF_COOKIE = 'XSRF-TOKEN'
const CSRF_HEADER = 'X-XSRF-TOKEN'
const METHODS_WITH_CSRF = ['POST', 'PUT', 'PATCH', 'DELETE']

const UNEXPECTED_ERROR = 'Error inesperado. Inténtalo de nuevo.'
const NETWORK_ERROR = 'No se puede conectar con el servidor.'

export type FieldErrors = Record<string, string>

export class ApiError extends Error {
  status: number
  errores: FieldErrors

  constructor(message: string, status: number, errores: FieldErrors = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.errores = errores
  }
}

type RequestOptions = {
  method?: string
  body?: unknown
}

function readCsrfToken(): string | null {
  const entry = document.cookie
    .split('; ')
    .find((cookie) => cookie.startsWith(`${CSRF_COOKIE}=`))

  return entry ? decodeURIComponent(entry.slice(CSRF_COOKIE.length + 1)) : null
}

function toFieldErrors(value: unknown): FieldErrors {
  if (typeof value !== 'object' || value === null) {
    return {}
  }

  const errors: FieldErrors = {}
  for (const [field, message] of Object.entries(value)) {
    if (typeof message === 'string') {
      errors[field] = message
    }
  }
  return errors
}

async function readProblem(
  response: Response,
): Promise<{ detail: string; errores: FieldErrors }> {
  try {
    const body: { detail?: unknown; errores?: unknown } = await response.json()
    return {
      detail: typeof body.detail === 'string' ? body.detail : UNEXPECTED_ERROR,
      errores: toFieldErrors(body.errores),
    }
  } catch {
    return { detail: UNEXPECTED_ERROR, errores: {} }
  }
}

function toRequestBody(body: unknown): BodyInit | undefined {
  if (body === undefined) {
    return undefined
  }
  if (body instanceof FormData) {
    return body
  }
  return JSON.stringify(body)
}

export function resolveAssetUrl(path: string): string {
  return new URL(path, API_URL).href
}

export async function request<T>(
  path: string,
  options: RequestOptions = {},
): Promise<T> {
  const method = options.method ?? 'GET'
  const headers: Record<string, string> = {}

  const isFormData = options.body instanceof FormData

  if (options.body !== undefined && !isFormData) {
    headers['Content-Type'] = 'application/json'
  }

  if (METHODS_WITH_CSRF.includes(method)) {
    const token = readCsrfToken()
    if (token) {
      headers[CSRF_HEADER] = token
    }
  }

  let response: Response
  try {
    response = await fetch(`${API_URL}${path}`, {
      method,
      headers,
      credentials: 'include',
      body: toRequestBody(options.body),
    })
  } catch {
    throw new ApiError(NETWORK_ERROR, 0)
  }

  if (!response.ok) {
    const { detail, errores } = await readProblem(response)
    throw new ApiError(detail, response.status, errores)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return response.json()
}
