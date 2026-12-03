import { useId } from 'react'
import type { InputHTMLAttributes, ReactNode } from 'react'
import ErrorOctagon from './ErrorOctagon.tsx'
import styles from './Checkbox.module.css'

type CheckboxProps = Omit<InputHTMLAttributes<HTMLInputElement>, 'type'> & {
  error?: string
  children: ReactNode
}

export default function Checkbox({
  error,
  id,
  children,
  ...rest
}: CheckboxProps) {
  const generatedId = useId()
  const inputId = id ?? generatedId
  const errorId = `${inputId}-error`

  return (
    <div className={styles.field}>
      <div className={styles.row}>
        <input
          {...rest}
          type="checkbox"
          id={inputId}
          className={`${styles.input} ${error ? styles.inputError : ''}`}
          aria-invalid={error ? true : undefined}
          aria-describedby={error ? errorId : undefined}
        />
        <label className={styles.label} htmlFor={inputId}>
          {children}
        </label>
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
