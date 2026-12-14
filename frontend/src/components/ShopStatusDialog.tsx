import { useState } from 'react'
import { ApiError } from '../services/apiClient.ts'
import Alert from './Alert.tsx'
import Button from './Button.tsx'
import ErrorOctagon from './ErrorOctagon.tsx'
import Modal from './Modal.tsx'
import styles from './ShopStatusDialog.module.css'

export type StatusChange = 'suspension' | 'deactivation'

type ShopStatusDialogProps = {
  change: StatusChange
  shopName: string
  onConfirm: () => Promise<void>
  onClose: () => void
}

const CONTENT: Record<
  StatusChange,
  { title: (name: string) => string; paragraphs: string[]; confirm: string }
> = {
  suspension: {
    title: (name) => `¿Suspender «${name}»?`,
    paragraphs: [
      'Efectos inmediatos: dejará de aparecer en el mapa y no podrá publicar ofertas; sus ofertas vigentes dejarán de mostrarse.',
      'Conserva el inicio de sesión, su panel de inventario y las incidencias. Puedes reactivarlo cuando quieras.',
    ],
    confirm: 'Suspender comercio',
  },
  deactivation: {
    title: (name) => `¿Dar de baja «${name}»?`,
    paragraphs: [
      'La baja es definitiva. Efectos inmediatos: no aparecerá en el mapa ni podrá publicar ofertas, y no podrá iniciar sesión.',
      'Pasará a la lista interna de comercios dados de baja.',
    ],
    confirm: 'Dar de baja definitivamente',
  },
}

function TriangleIcon() {
  return (
    <svg width="24" height="24" viewBox="0 0 24 24" aria-hidden="true">
      <polygon points="12,2.5 22.5,20.5 1.5,20.5" fill="var(--neutral-900)" />
    </svg>
  )
}

export default function ShopStatusDialog({
  change,
  shopName,
  onConfirm,
  onClose,
}: ShopStatusDialogProps) {
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const content = CONTENT[change]

  async function handleConfirm() {
    setLoading(true)
    setError(null)
    try {
      await onConfirm()
    } catch (caught) {
      setError(
        caught instanceof ApiError
          ? caught.message
          : 'Error inesperado. Inténtalo de nuevo.',
      )
      setLoading(false)
    }
  }

  return (
    <Modal
      title={content.title(shopName)}
      onClose={loading ? () => undefined : onClose}
      showClose={false}
      icon={
        change === 'deactivation' ? (
          <ErrorOctagon className={styles.icon} />
        ) : (
          <TriangleIcon />
        )
      }
      footer={
        <div className={styles.actions}>
          <Button type="button" loading={loading} onClick={handleConfirm}>
            {content.confirm}
          </Button>
          <Button
            type="button"
            variant="secondary"
            disabled={loading}
            onClick={onClose}
          >
            Cancelar
          </Button>
        </div>
      }
    >
      <div className={styles.body}>
        {content.paragraphs.map((paragraph) => (
          <p key={paragraph}>{paragraph}</p>
        ))}
      </div>
      {error && <Alert variant="error">{error}</Alert>}
    </Modal>
  )
}
