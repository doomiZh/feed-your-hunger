import { Navigate, Outlet, useLocation } from 'react-router'
import { useSession } from '../hooks/useSession.ts'
import type { Role } from '../types/auth.ts'
import { buildAuthPath, getHomePath } from './paths.ts'

type ProtectedRouteProps = {
  allowedRoles?: Role[]
}

function ProtectedRoute({ allowedRoles }: ProtectedRouteProps) {
  const { status, session } = useSession()
  const location = useLocation()

  if (status === 'loading') {
    return <p role="status">Comprobando sesión…</p>
  }

  if (status === 'error') {
    return <p role="alert">No se puede conectar con el servidor.</p>
  }

  if (session === null) {
    const requestedPath = location.pathname + location.search + location.hash
    return <Navigate to={buildAuthPath('/login', requestedPath)} replace />
  }

  if (allowedRoles !== undefined && !allowedRoles.includes(session.rol)) {
    return <Navigate to={getHomePath(session.rol)} replace />
  }

  return <Outlet />
}

export default ProtectedRoute
