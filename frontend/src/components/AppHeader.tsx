import { useId, useState } from 'react'
import type { ReactNode } from 'react'
import { Link, NavLink } from 'react-router'
import logoUrl from '../assets/logo/fyh-horizontal.svg'
import LogoutButton from './LogoutButton.tsx'
import styles from './AppHeader.module.css'

export type HeaderLink = {
  to: string
  label: string
}

type AppHeaderProps = {
  homePath: string
  navLabel: string
  links: HeaderLink[]
  accountName?: string | null
  expandFrom?: 'tablet' | 'desktop'
  actions?: ReactNode
  menuActions?: ReactNode
}

function navClass({ isActive }: { isActive: boolean }) {
  return isActive ? `${styles.navLink} ${styles.active}` : styles.navLink
}

export default function AppHeader({
  homePath,
  navLabel,
  links,
  accountName,
  expandFrom = 'desktop',
  actions,
  menuActions,
}: AppHeaderProps) {
  const [menuOpen, setMenuOpen] = useState(false)
  const menuId = useId()

  return (
    <header
      className={`${styles.header} ${expandFrom === 'tablet' ? styles.fromTablet : ''}`}
    >
      <div className={styles.bar}>
        <Link to={homePath} className={styles.logoLink}>
          <img
            src={logoUrl}
            alt="Feed Your Hunger, logotipo de la web"
            className={styles.logo}
          />
        </Link>
        <nav className={styles.desktopNav} aria-label={navLabel}>
          {links.map((link) => (
            <NavLink key={link.to} to={link.to} className={navClass}>
              {link.label}
            </NavLink>
          ))}
        </nav>
        {accountName && <p className={styles.accountName}>{accountName}</p>}
        {actions === undefined ? (
          <div className={styles.desktopLogout}>
            <LogoutButton variant="secondary" />
          </div>
        ) : (
          <div className={styles.desktopActions}>{actions}</div>
        )}
        <button
          type="button"
          className={styles.menuButton}
          aria-label="Menú"
          aria-expanded={menuOpen}
          aria-controls={menuId}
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
        <div className={styles.mobileMenu} id={menuId}>
          <nav aria-label={navLabel}>
            {links.map((link) => (
              <NavLink
                key={link.to}
                to={link.to}
                className={navClass}
                onClick={() => setMenuOpen(false)}
              >
                {link.label}
              </NavLink>
            ))}
          </nav>
          {menuActions === undefined ? (
            <LogoutButton variant="secondary" />
          ) : (
            menuActions
          )}
        </div>
      )}
    </header>
  )
}
