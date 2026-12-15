import { formatCost } from '../utils/catalogFormat.ts'
import styles from './CostCard.module.css'

type CostCardProps = {
  cost: number | null
}

export default function CostCard({ cost }: CostCardProps) {
  if (cost === null) {
    return (
      <div className={styles.card}>
        <p className={styles.label}>Costo no estimado</p>
        <p className={styles.missing}>
          No se puede estimar el costo de esta receta.
        </p>
      </div>
    )
  }

  return (
    <div className={styles.card}>
      <p className={styles.label}>Costo estimado</p>
      <p className={styles.amount}>{formatCost(cost)}</p>
      <p className={styles.note}>
        Es el precio de comprar los ingredientes en tienda, no el de las
        cantidades que usa la receta.
      </p>
    </div>
  )
}
