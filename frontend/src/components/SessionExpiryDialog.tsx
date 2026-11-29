import { useEffect, useId, useRef } from 'react'
import Alert from './Alert.tsx'
import Button from './Button.tsx'
import styles from './SessionExpiryDialog.module.css'

export type SessionExpiryStatus = 'countdown' | 'renewing' | 'error' | 'expired'

type SessionExpiryDialogProps = {
  status: SessionExpiryStatus
  secondsLeft: number
  onRenew: () => void
  onLogout: () => void
  onLogin: () => void
}

function formatCountdown(totalSeconds: number): string {
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60
  return `${minutes}:${String(seconds).padStart(2, '0')}`
}

function getAnnouncement(secondsLeft: number): string {
  if (secondsLeft > 30) {
    return ''
  }
  return secondsLeft > 10 ? 'Quedan 30 segundos' : 'Quedan 10 segundos'
}

function InfoRingIcon() {
  return (
    <svg
      className={styles.icon}
      width="24"
      height="24"
      viewBox="0 0 24 24"
      aria-hidden="true"
    >
      <circle
        cx="12"
        cy="12"
        r="10"
        fill="none"
        stroke="var(--status-info-icon)"
        strokeWidth="2"
      />
      <circle cx="12" cy="7.5" r="1.25" fill="var(--status-info-icon)" />
      <rect
        x="11"
        y="10.5"
        width="2"
        height="6.5"
        rx="1"
        fill="var(--status-info-icon)"
      />
    </svg>
  )
}

export default function SessionExpiryDialog({
  status,
  secondsLeft,
  onRenew,
  onLogout,
  onLogin,
}: SessionExpiryDialogProps) {
  const dialogRef = useRef<HTMLDialogElement>(null)
  const primaryRef = useRef<HTMLButtonElement>(null)
  const titleId = useId()
  const descriptionId = useId()

  useEffect(() => {
    const dialog = dialogRef.current
    if (dialog && !dialog.open) {
      dialog.showModal()
    }
    return () => dialog?.close()
  }, [])

  useEffect(() => {
    if (status !== 'renewing') {
      primaryRef.current?.focus()
    }
  }, [status])

  const isExpired = status === 'expired'
  const isRenewing = status === 'renewing'

  return (
    <dialog
      ref={dialogRef}
      className={styles.dialog}
      role="alertdialog"
      aria-labelledby={titleId}
      aria-describedby={descriptionId}
      onCancel={(event) => event.preventDefault()}
      onClose={(event) => {
        if (!event.currentTarget.open) {
          event.currentTarget.showModal()
        }
      }}
    >
      {isExpired && <InfoRingIcon />}
      <h2 id={titleId} className={styles.title}>
        {isExpired
          ? 'Tu sesión ha caducado'
          : 'Tu sesión está a punto de caducar'}
      </h2>
      <p id={descriptionId} className={styles.description}>
        {isExpired
          ? 'Por seguridad, cerramos tu sesión tras 5 minutos sin actividad. Inicia sesión de nuevo para continuar.'
          : 'Por inactividad, tu sesión se cerrará automáticamente. Pulsa «Mantener sesión» para seguir trabajando.'}
      </p>
      {!isExpired && (
        <>
          <div className={styles.countdown}>
            <span>Se cerrará en</span>
            <span className={styles.time} aria-hidden="true">
              {formatCountdown(secondsLeft)}
            </span>
          </div>
          <p className={styles.srOnly} aria-live="polite">
            {getAnnouncement(secondsLeft)}
          </p>
        </>
      )}
      {status === 'error' && (
        <Alert variant="error">
          No se pudo mantener la sesión. Comprueba tu conexión e inténtalo de
          nuevo.
        </Alert>
      )}
      <div className={styles.actions}>
        {isExpired ? (
          <Button ref={primaryRef} type="button" onClick={onLogin}>
            Iniciar sesión
          </Button>
        ) : (
          <>
            <Button
              ref={primaryRef}
              type="button"
              loading={isRenewing}
              onClick={onRenew}
            >
              {isRenewing
                ? 'Renovando…'
                : status === 'error'
                  ? 'Reintentar'
                  : 'Mantener sesión'}
            </Button>
            <Button
              type="button"
              variant="secondary"
              disabled={isRenewing}
              onClick={onLogout}
            >
              Cerrar sesión
            </Button>
          </>
        )}
      </div>
    </dialog>
  )
}
