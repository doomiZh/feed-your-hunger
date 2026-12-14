import styles from './Switch.module.css'

type SwitchProps = {
  checked: boolean
  label: string
  onChange: (checked: boolean) => void
  accessibleLabel?: string
  disabled?: boolean
}

export default function Switch({
  checked,
  label,
  onChange,
  accessibleLabel,
  disabled = false,
}: SwitchProps) {
  return (
    <button
      type="button"
      role="switch"
      aria-checked={checked}
      aria-label={accessibleLabel}
      disabled={disabled}
      className={`${styles.switch} ${checked ? styles.on : ''}`}
      onClick={() => onChange(!checked)}
    >
      <span className={styles.track} aria-hidden="true">
        <span className={styles.thumb} />
      </span>
      <span className={styles.text}>{label}</span>
    </button>
  )
}
