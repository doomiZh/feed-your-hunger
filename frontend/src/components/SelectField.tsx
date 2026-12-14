import { useId } from 'react'
import type { ReactNode, SelectHTMLAttributes } from 'react'
import ErrorOctagon from './ErrorOctagon.tsx'
import styles from './SelectField.module.css'

type SelectFieldProps = SelectHTMLAttributes<HTMLSelectElement> & {
  label: string
  optional?: boolean
  hint?: string
  error?: string
  hideLabel?: boolean
  children: ReactNode
}

function Chevron() {
  return (
    <svg
      className={styles.chevron}
      width="20"
      height="20"
      viewBox="0 0 20 20"
      aria-hidden="true"
    >
      <path
        d="M5 7.5 10 12.5 15 7.5"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

export default function SelectField({
  label,
  optional = false,
  hint,
  error,
  hideLabel = false,
  id,
  children,
  ...rest
}: SelectFieldProps) {
  const generatedId = useId()
  const selectId = id ?? generatedId
  const hintId = `${selectId}-hint`
  const errorId = `${selectId}-error`
  const describedBy = [hint ? hintId : null, error ? errorId : null]
    .filter(Boolean)
    .join(' ')

  return (
    <div className={styles.field}>
      <label
        className={hideLabel ? styles.labelHidden : styles.label}
        htmlFor={selectId}
      >
        {label}
        {optional && <span className={styles.optional}>(opcional)</span>}
      </label>
      <div className={`${styles.box} ${error ? styles.boxError : ''}`}>
        <select
          {...rest}
          id={selectId}
          className={styles.select}
          aria-invalid={error ? true : undefined}
          aria-describedby={describedBy || undefined}
        >
          {children}
        </select>
        <Chevron />
      </div>
      {hint && (
        <p className={styles.hint} id={hintId}>
          {hint}
        </p>
      )}
      {error && (
        <p className={styles.error} id={errorId}>
          <ErrorOctagon className={styles.errorIcon} />
          <span>{error}</span>
        </p>
      )}
    </div>
  )
}
