import type { ReactNode } from 'react'
import ErrorOctagon from './ErrorOctagon.tsx'
import styles from './Alert.module.css'

type AlertVariant = 'error' | 'warning' | 'success' | 'info'

type AlertProps = {
  variant: AlertVariant
  action?: ReactNode
  children: ReactNode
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

function SuccessIcon() {
  return (
    <svg
      className={styles.icon}
      width="16"
      height="16"
      viewBox="0 0 16 16"
      aria-hidden="true"
    >
      <circle cx="8" cy="8" r="7" fill="var(--status-success-icon)" />
    </svg>
  )
}

function InfoIcon() {
  return (
    <svg
      className={styles.icon}
      width="16"
      height="16"
      viewBox="0 0 16 16"
      aria-hidden="true"
    >
      <circle
        cx="8"
        cy="8"
        r="6.25"
        fill="none"
        stroke="var(--status-info-icon)"
        strokeWidth="1.5"
      />
      <rect
        x="7.25"
        y="7"
        width="1.5"
        height="4.5"
        rx="0.75"
        fill="var(--status-info-icon)"
      />
      <circle cx="8" cy="5" r="0.9" fill="var(--status-info-icon)" />
    </svg>
  )
}

function AlertIcon({ variant }: { variant: AlertVariant }) {
  switch (variant) {
    case 'error':
      return <ErrorOctagon className={styles.icon} />
    case 'warning':
      return <WarningIcon />
    case 'success':
      return <SuccessIcon />
    case 'info':
      return <InfoIcon />
  }
}

export default function Alert({ variant, action, children }: AlertProps) {
  const urgent = variant === 'error' || variant === 'warning'

  return (
    <div
      className={`${styles.alert} ${styles[variant]}`}
      role={urgent ? 'alert' : 'status'}
    >
      <AlertIcon variant={variant} />
      <div className={styles.content}>
        <p className={styles.message}>{children}</p>
        {action}
      </div>
    </div>
  )
}
