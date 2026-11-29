import { useLocation, useNavigate } from 'react-router'
import { useSession } from '../hooks/useSession.ts'
import { useSessionExpiry } from '../hooks/useSessionExpiry.ts'
import { buildAuthPath } from '../routes/paths.ts'
import { logout } from '../services/authService.ts'
import SessionExpiryDialog from './SessionExpiryDialog.tsx'

export default function SessionExpiryGuard() {
  const navigate = useNavigate()
  const location = useLocation()
  const { setSession } = useSession()
  const { status, secondsLeft, renew } = useSessionExpiry()

  async function handleLogout() {
    try {
      await logout()
    } catch {
      return
    }
    await navigate('/', { replace: true, flushSync: true })
    setSession(null)
  }

  async function handleLogin() {
    const currentPath = `${location.pathname}${location.search}${location.hash}`
    setSession(null)
    await navigate(buildAuthPath('/login', currentPath), { replace: true })
  }

  if (status === 'hidden') {
    return null
  }

  return (
    <SessionExpiryDialog
      status={status}
      secondsLeft={secondsLeft}
      onRenew={renew}
      onLogout={handleLogout}
      onLogin={handleLogin}
    />
  )
}
