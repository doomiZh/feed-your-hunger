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

export class ApiError extends Error {
  status: number

  constructor(message: string, status: number) {
    super(message)
    this.name = 'ApiError'
    this.status = status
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

async function readDetail(response: Response): Promise<string> {
  try {
    const body: { detail?: unknown } = await response.json()
    return typeof body.detail === 'string' ? body.detail : UNEXPECTED_ERROR
  } catch {
    return UNEXPECTED_ERROR
  }
}

export async function request<T>(
  path: string,
  options: RequestOptions = {},
): Promise<T> {
  const method = options.method ?? 'GET'
  const headers: Record<string, string> = {}

  if (options.body !== undefined) {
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
      body:
        options.body === undefined ? undefined : JSON.stringify(options.body),
    })
  } catch {
    throw new ApiError(NETWORK_ERROR, 0)
  }

  if (!response.ok) {
    throw new ApiError(await readDetail(response), response.status)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return response.json()
}
