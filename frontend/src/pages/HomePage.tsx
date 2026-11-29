import { Link } from 'react-router'
import LogoutButton from '../components/LogoutButton.tsx'
import { useSession } from '../hooks/useSession.ts'

function HomePage() {
  const { status, session } = useSession()

  return (
    <>
      <h1>Feed Your Hunger</h1>
      {status === 'loading' && <p>Comprobando sesión…</p>}
      {status === 'error' && <p>No se puede conectar con el servidor.</p>}
      {status === 'ready' && session === null && (
        <p>
          Sin sesión iniciada. <Link to="/login">Iniciar sesión</Link>
        </p>
      )}
      {status === 'ready' && session !== null && (
        <>
          <p>
            Sesión iniciada: {session.correo} ({session.rol})
          </p>
          <LogoutButton />
        </>
      )}
    </>
  )
}

export default HomePage
