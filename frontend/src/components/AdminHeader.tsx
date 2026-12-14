import { useState } from 'react'
import { Link, NavLink } from 'react-router'
import logoUrl from '../assets/logo/fyh-horizontal.svg'
import LogoutButton from './LogoutButton.tsx'
import styles from './AdminHeader.module.css'

function navClass({ isActive }: { isActive: boolean }) {
  return isActive ? `${styles.navLink} ${styles.active}` : styles.navLink
}

export default function AdminHeader() {
  const [menuOpen, setMenuOpen] = useState(false)

  return (
    <header className={styles.header}>
      <div className={styles.bar}>
        <Link to="/admin/shops" className={styles.logoLink}>
          <img
            src={logoUrl}
            alt="Feed Your Hunger, logotipo de la web"
            className={styles.logo}
          />
        </Link>
        <nav className={styles.desktopNav} aria-label="Administración">
          <NavLink to="/admin/shops" className={navClass}>
            Comercios
          </NavLink>
        </nav>
        <div className={styles.desktopLogout}>
          <LogoutButton variant="secondary" />
        </div>
        <button
          type="button"
          className={styles.menuButton}
          aria-label="Menú"
          aria-expanded={menuOpen}
          aria-controls="admin-menu"
          onClick={() => setMenuOpen((open) => !open)}
        >
          <svg width="24" height="24" viewBox="0 0 24 24" aria-hidden="true">
            <path
              d="M4 7h16M4 12h16M4 17h16"
              stroke="currentColor"
              strokeWidth="1.8"
              strokeLinecap="round"
            />
          </svg>
        </button>
      </div>
      {menuOpen && (
        <div className={styles.mobileMenu} id="admin-menu">
          <nav aria-label="Administración">
            <NavLink
              to="/admin/shops"
              className={navClass}
              onClick={() => setMenuOpen(false)}
            >
              Comercios
            </NavLink>
          </nav>
          <LogoutButton variant="secondary" />
        </div>
      )}
    </header>
  )
}
