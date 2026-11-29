import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, Navigate, useSearchParams } from 'react-router'
import logoUrl from '../assets/logo/fyh-horizontal.svg'
import Alert from '../components/Alert.tsx'
import Button from '../components/Button.tsx'
import TextField from '../components/TextField.tsx'
import { useSession } from '../hooks/useSession.ts'
import {
  RETURN_PARAM,
  buildAuthPath,
  getPostLoginPath,
} from '../routes/paths.ts'
import { ApiError } from '../services/apiClient.ts'
import { login } from '../services/authService.ts'
import styles from './LoginPage.module.css'

const RATE_LIMIT_WAIT_MS = 60_000
const TOO_MANY_REQUESTS = 429

type FormState =
  | { status: 'idle' }
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | { status: 'rateLimited'; message: string }

export default function LoginPage() {
  const { session: currentSession, setSession } = useSession()
  const [searchParams] = useSearchParams()
  const returnPath = searchParams.get(RETURN_PARAM)
  const [correo, setCorreo] = useState('')
  const [contrasena, setContrasena] = useState('')
  const [state, setState] = useState<FormState>({ status: 'idle' })

  useEffect(() => {
    if (state.status !== 'rateLimited') {
      return
    }
    const timer = setTimeout(
      () => setState({ status: 'idle' }),
      RATE_LIMIT_WAIT_MS,
    )
    return () => clearTimeout(timer)
  }, [state.status])

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setState({ status: 'loading' })
    try {
      const newSession = await login(correo, contrasena)
      setSession(newSession)
    } catch (error) {
      if (error instanceof ApiError && error.status === TOO_MANY_REQUESTS) {
        setState({ status: 'rateLimited', message: error.message })
      } else if (error instanceof ApiError) {
        setState({ status: 'error', message: error.message })
      } else {
        setState({
          status: 'error',
          message: 'Error inesperado. Inténtalo de nuevo.',
        })
      }
    }
  }

  if (currentSession !== null) {
    return (
      <Navigate to={getPostLoginPath(currentSession.rol, returnPath)} replace />
    )
  }

  const registerPath =
    returnPath === null ? '/register' : buildAuthPath('/register', returnPath)
  const loading = state.status === 'loading'
  const rateLimited = state.status === 'rateLimited'

  return (
    <div className={styles.page}>
      <header className={styles.header}>
        <Link to="/" className={styles.logoLink}>
          <img
            src={logoUrl}
            alt="Feed Your Hunger, logotipo de la web"
            className={styles.logo}
          />
        </Link>
      </header>
      <main className={styles.main}>
        <form className={styles.card} onSubmit={handleSubmit}>
          <div className={styles.intro}>
            <h1 className={styles.title}>Inicia sesión</h1>
            <p className={styles.subtitle}>Entra con tu correo y contraseña.</p>
          </div>

          {state.status === 'error' && (
            <Alert variant="error">{state.message}</Alert>
          )}
          {state.status === 'rateLimited' && (
            <Alert variant="warning">{state.message}</Alert>
          )}

          <div className={styles.fields}>
            <TextField
              label="Correo"
              type="email"
              name="correo"
              autoComplete="email"
              placeholder="nombre@correo.com"
              value={correo}
              onChange={(event) => setCorreo(event.target.value)}
              required
            />
            <TextField
              label="Contraseña"
              type="password"
              name="contrasena"
              autoComplete="current-password"
              placeholder="Tu contraseña"
              value={contrasena}
              onChange={(event) => setContrasena(event.target.value)}
              required
            />
          </div>

          <Link to="/forgot-password" className={styles.forgot}>
            ¿Olvidaste tu contraseña?
          </Link>

          <Button type="submit" loading={loading} disabled={rateLimited}>
            {loading ? 'Iniciando sesión…' : 'Iniciar sesión'}
          </Button>

          <p className={styles.register}>
            ¿No tienes cuenta? <Link to={registerPath}>Crear cuenta</Link>
          </p>
        </form>
      </main>
    </div>
  )
}
