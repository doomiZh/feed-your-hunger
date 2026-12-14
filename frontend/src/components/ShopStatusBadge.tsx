import type { ShopStatus } from '../types/auth.ts'
import ErrorOctagon from './ErrorOctagon.tsx'
import styles from './ShopStatusBadge.module.css'

const LABELS: Record<ShopStatus, string> = {
  ACTIVO: 'Activo',
  SUSPENDIDO: 'Suspendido',
  BAJA: 'De baja',
}

function StatusIcon({ status }: { status: ShopStatus }) {
  if (status === 'BAJA') {
    return <ErrorOctagon className={styles.icon} />
  }

  return (
    <svg
      className={styles.icon}
      width="16"
      height="16"
      viewBox="0 0 16 16"
      aria-hidden="true"
    >
      {status === 'ACTIVO' ? (
        <circle cx="8" cy="8" r="7" fill="var(--status-success-icon)" />
      ) : (
        <polygon points="8,1.5 15,14 1,14" fill="var(--status-warning-fg)" />
      )}
    </svg>
  )
}

export default function ShopStatusBadge({ status }: { status: ShopStatus }) {
  return (
    <span className={`${styles.badge} ${styles[status]}`}>
      <StatusIcon status={status} />
      {LABELS[status]}
    </span>
  )
}
