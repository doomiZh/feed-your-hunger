import { Link, NavLink, useLocation } from 'react-router'
import { useSession } from '../hooks/useSession.ts'
import { buildAuthPath } from '../routes/paths.ts'
import AdminHeader from './AdminHeader.tsx'
import AppHeader from './AppHeader.tsx'
import ShopHeader from './ShopHeader.tsx'
import styles from './CatalogHeader.module.css'

const CATALOG_LINKS = [
  { to: '/', label: 'Catálogo' },
  { to: '/offers', label: 'Ofertas' },
]

export default function CatalogHeader() {
  const { session } = useSession()
  const location = useLocation()

  if (session?.rol === 'ADMINISTRADOR') {
    return <AdminHeader />
  }
  if (session?.rol === 'COMERCIO') {
    return <ShopHeader />
  }
  if (session?.rol === 'CLIENTE') {
    return <AppHeader homePath="/" navLabel="Principal" links={CATALOG_LINKS} />
  }

  const currentPath = location.pathname + location.search
  const registerPath = buildAuthPath('/register', currentPath)
  const loginPath = buildAuthPath('/login', currentPath)

  return (
    <AppHeader
      homePath="/"
      navLabel="Principal"
      links={CATALOG_LINKS}
      actions={
        <>
          <Link to={registerPath} className={styles.textLink}>
            Registrarse
          </Link>
          <Link to={loginPath} className={styles.primaryLink}>
            Iniciar sesión
          </Link>
        </>
      }
      menuActions={
        <nav className={styles.menuLinks} aria-label="Cuenta">
          <NavLink to={registerPath} className={styles.menuLink}>
            Registrarse
          </NavLink>
          <NavLink to={loginPath} className={styles.menuLink}>
            Iniciar sesión
          </NavLink>
        </nav>
      }
    />
  )
}
