import styles from './SavedIndicator.module.css'

export default function SavedIndicator() {
  return (
    <span className={styles.saved} role="status">
      <svg width="14" height="14" viewBox="0 0 14 14" aria-hidden="true">
        <circle cx="7" cy="7" r="7" fill="var(--status-success-icon)" />
      </svg>
      Guardado
    </span>
  )
}
