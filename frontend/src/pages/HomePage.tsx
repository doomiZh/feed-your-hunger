import { useEffect, useState } from 'react'
import { getCurrentSession } from '../services/authService.ts'
import type { Session } from '../types/auth.ts'

type SessionState =
  | { status: 'loading' }
  | { status: 'ready'; session: Session | null }
  | { status: 'error'; message: string }

function HomePage() {
  const [state, setState] = useState<SessionState>({ status: 'loading' })

  useEffect(() => {
    let cancelled = false

    getCurrentSession()
      .then((session) => {
        if (!cancelled) {
          setState({ status: 'ready', session })
        }
      })
      .catch((error: unknown) => {
        if (!cancelled) {
          const message =
            error instanceof Error ? error.message : 'Error inesperado.'
          setState({ status: 'error', message })
        }
      })

    return () => {
      cancelled = true
    }
  }, [])

  return (
    <>
      <h1>Feed Your Hunger</h1>
      {state.status === 'loading' && <p>Comprobando sesión…</p>}
      {state.status === 'error' && <p>{state.message}</p>}
      {state.status === 'ready' && state.session === null && (
        <p>Sin sesión iniciada.</p>
      )}
      {state.status === 'ready' && state.session !== null && (
        <p>
          Sesión iniciada: {state.session.correo} ({state.session.rol})
        </p>
      )}
    </>
  )
}

export default HomePage
