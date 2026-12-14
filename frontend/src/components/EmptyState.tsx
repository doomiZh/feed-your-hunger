import type { ReactNode } from 'react'
import styles from './EmptyState.module.css'

type EmptyStateProps = {
  title: string
  text: string
  action?: ReactNode
  icon?: ReactNode
}

function InfoRing() {
  return (
    <svg width="24" height="24" viewBox="0 0 24 24" aria-hidden="true">
      <circle
        cx="12"
        cy="12"
        r="9.25"
        fill="none"
        stroke="var(--status-info-icon)"
        strokeWidth="1.5"
      />
      <rect
        x="11.25"
        y="10.5"
        width="1.5"
        height="6.5"
        rx="0.75"
        fill="var(--status-info-icon)"
      />
      <circle cx="12" cy="7.75" r="1" fill="var(--status-info-icon)" />
    </svg>
  )
}

export default function EmptyState({
  title,
  text,
  action,
  icon,
}: EmptyStateProps) {
  return (
    <div className={styles.empty} role="status">
      {icon ?? <InfoRing />}
      <p className={styles.title}>{title}</p>
      <p className={styles.text}>{text}</p>
      {action}
    </div>
  )
}
