import styles from './RecipeCardSkeleton.module.css'

export default function RecipeCardSkeleton() {
  return (
    <div className={styles.card} aria-hidden="true">
      <div className={styles.media} />
      <div className={styles.body}>
        <span className={`${styles.line} ${styles.title}`} />
        <span className={styles.line} />
        <span className={styles.line} />
        <span className={`${styles.line} ${styles.short}`} />
      </div>
    </div>
  )
}
