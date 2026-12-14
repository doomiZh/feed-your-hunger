import { useState } from 'react'
import { useNavigate } from 'react-router'
import { useSession } from '../hooks/useSession.ts'
import { ApiError } from '../services/apiClient.ts'
import { logout } from '../services/authService.ts'
import Alert from './Alert.tsx'
import Button from './Button.tsx'

type LogoutState =
  | { status: 'idle' }
  | { status: 'loading' }
  | { status: 'error'; message: string }

type LogoutButtonProps = {
  variant?: 'primary' | 'secondary'
  className?: string
}

function LogoutButton({ variant = 'primary', className }: LogoutButtonProps) {
  const navigate = useNavigate()
  const { setSession } = useSession()
  const [state, setState] = useState<LogoutState>({ status: 'idle' })

  async function handleClick() {
    setState({ status: 'loading' })
    try {
      await logout()
    } catch (error) {
      const message =
        error instanceof ApiError
          ? error.message
          : 'Error inesperado. Inténtalo de nuevo.'
      setState({ status: 'error', message })
      return
    }
    await navigate('/', { replace: true, flushSync: true })
    setSession(null)
  }

  return (
    <>
      {state.status === 'error' && (
        <Alert variant="error">{state.message}</Alert>
      )}
      <Button
        type="button"
        variant={variant}
        className={className}
        loading={state.status === 'loading'}
        onClick={handleClick}
      >
        {state.status === 'loading' ? 'Cerrando sesión…' : 'Cerrar sesión'}
      </Button>
    </>
  )
}

export default LogoutButton
