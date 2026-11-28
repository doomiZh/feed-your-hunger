import type { ReactNode } from 'react'
import styles from './Alert.module.css'

type AlertProps = {
  variant: 'error' | 'warning'
  children: ReactNode
}

function ErrorIcon() {
  return (
    <svg
      className={styles.icon}
      width="20"
      height="20"
      viewBox="0 0 20 20"
      aria-hidden="true"
    >
      <polygon
        points="6.5,1 13.5,1 19,6.5 19,13.5 13.5,19 6.5,19 1,13.5 1,6.5"
        fill="var(--status-error-icon)"
      />
      <rect x="9.1" y="5.5" width="1.8" height="6" rx="0.9" fill="#fff" />
      <circle cx="10" cy="14" r="1.1" fill="#fff" />
    </svg>
  )
}

function WarningIcon() {
  return (
    <svg
      className={styles.icon}
      width="16"
      height="16"
      viewBox="0 0 16 16"
      aria-hidden="true"
    >
      <polygon points="8,1.5 15,14 1,14" fill="var(--status-warning-fg)" />
      <rect
        x="7.2"
        y="5.8"
        width="1.6"
        height="4.2"
        rx="0.8"
        fill="var(--status-warning-bg)"
      />
      <circle cx="8" cy="11.8" r="0.9" fill="var(--status-warning-bg)" />
    </svg>
  )
}

export default function Alert({ variant, children }: AlertProps) {
  return (
    <div className={`${styles.alert} ${styles[variant]}`} role="alert">
      {variant === 'error' ? <ErrorIcon /> : <WarningIcon />}
      <p className={styles.message}>{children}</p>
    </div>
  )
}
