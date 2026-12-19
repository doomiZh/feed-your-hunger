import styles from './OfferCardSkeleton.module.css'

export default function OfferCardSkeleton() {
  return (
    <div className={styles.card} aria-hidden="true">
      <div className={styles.media} />
      <div className={styles.body}>
        <span className={`${styles.line} ${styles.badge}`} />
        <span className={`${styles.line} ${styles.title}`} />
        <span className={`${styles.line} ${styles.price}`} />
        <span className={`${styles.line} ${styles.short}`} />
      </div>
    </div>
  )
}
