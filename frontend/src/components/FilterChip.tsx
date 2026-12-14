import styles from './FilterChip.module.css'

type FilterChipProps = {
  label: string
  onRemove: () => void
}

export default function FilterChip({ label, onRemove }: FilterChipProps) {
  return (
    <button
      type="button"
      className={styles.chip}
      onClick={onRemove}
      aria-label={`Quitar filtro ${label}`}
    >
      <span className={styles.visible}>
        {label}
        <svg width="12" height="12" viewBox="0 0 12 12" aria-hidden="true">
          <path
            d="M2.5 2.5l7 7M9.5 2.5l-7 7"
            stroke="currentColor"
            strokeWidth="1.6"
            strokeLinecap="round"
          />
        </svg>
      </span>
    </button>
  )
}
