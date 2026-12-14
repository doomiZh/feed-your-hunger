import Button from './Button.tsx'
import Modal from './Modal.tsx'
import styles from './UnavailableConfirmDialog.module.css'

type UnavailableConfirmDialogProps = {
  ingredientName: string
  offerEndDate: string
  onConfirm: () => void
  onClose: () => void
}

function TriangleIcon() {
  return (
    <svg width="24" height="24" viewBox="0 0 24 24" aria-hidden="true">
      <polygon points="12,2.5 22.5,20.5 1.5,20.5" fill="var(--neutral-900)" />
    </svg>
  )
}

export default function UnavailableConfirmDialog({
  ingredientName,
  offerEndDate,
  onConfirm,
  onClose,
}: UnavailableConfirmDialogProps) {
  return (
    <Modal
      title={`¿Marcar «${ingredientName}» como no disponible?`}
      onClose={onClose}
      showClose={false}
      icon={<TriangleIcon />}
      footer={
        <div className={styles.actions}>
          <Button type="button" onClick={onConfirm}>
            Sí, marcar no disponible
          </Button>
          <Button type="button" variant="secondary" onClick={onClose}>
            Cancelar
          </Button>
        </div>
      }
    >
      <p className={styles.body}>
        Este ingrediente tiene una oferta vigente hasta el {offerEndDate}. Si lo
        marcas como no disponible, la oferta dejará de mostrarse.
      </p>
    </Modal>
  )
}
