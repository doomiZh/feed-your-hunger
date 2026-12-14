import { useId } from 'react'
import ErrorOctagon from './ErrorOctagon.tsx'
import styles from './PriceField.module.css'

type PriceFieldProps = {
  label: string
  unit: string
  value: string
  onChange: (value: string) => void
  onCommit: () => void
  error?: string | null
  hideLabel?: boolean
}

export default function PriceField({
  label,
  unit,
  value,
  onChange,
  onCommit,
  error,
  hideLabel = false,
}: PriceFieldProps) {
  const inputId = useId()
  const errorId = `${inputId}-error`

  return (
    <div className={styles.field}>
      <label
        className={hideLabel ? styles.labelHidden : styles.label}
        htmlFor={inputId}
      >
        {label}
      </label>
      <div className={`${styles.box} ${error ? styles.boxError : ''}`}>
        <input
          id={inputId}
          className={styles.input}
          type="text"
          inputMode="decimal"
          autoComplete="off"
          placeholder="0,00"
          value={value}
          aria-invalid={error ? true : undefined}
          aria-describedby={error ? errorId : undefined}
          onChange={(event) => onChange(event.target.value)}
          onBlur={onCommit}
          onKeyDown={(event) => {
            if (event.key === 'Enter') {
              event.currentTarget.blur()
            }
          }}
        />
        <span className={styles.suffix} aria-hidden="true">
          € / {unit}
        </span>
      </div>
      {error && (
        <p className={styles.error} id={errorId}>
          <ErrorOctagon className={styles.errorIcon} />
          <span>{error}</span>
        </p>
      )}
    </div>
  )
}
