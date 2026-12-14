import { useId, useState } from 'react'
import type { InputHTMLAttributes } from 'react'
import ErrorOctagon from './ErrorOctagon.tsx'
import styles from './TextField.module.css'

type TextFieldProps = InputHTMLAttributes<HTMLInputElement> & {
  label: string
  hint?: string
  error?: string
}

export default function TextField({
  label,
  hint,
  error,
  type = 'text',
  id,
  ...rest
}: TextFieldProps) {
  const generatedId = useId()
  const inputId = id ?? generatedId
  const hintId = `${inputId}-hint`
  const errorId = `${inputId}-error`
  const [visible, setVisible] = useState(false)
  const isPassword = type === 'password'
  const describedBy = [hint ? hintId : null, error ? errorId : null]
    .filter(Boolean)
    .join(' ')

  return (
    <div
      className={`${styles.field} ${rest.disabled ? styles.fieldDisabled : ''}`}
    >
      <label className={styles.label} htmlFor={inputId}>
        {label}
      </label>
      <div className={`${styles.box} ${error ? styles.boxError : ''}`}>
        <input
          {...rest}
          id={inputId}
          className={styles.input}
          type={isPassword && visible ? 'text' : type}
          aria-invalid={error ? true : undefined}
          aria-describedby={describedBy || undefined}
        />
        {isPassword && (
          <button
            type="button"
            className={styles.toggle}
            aria-controls={inputId}
            aria-pressed={visible}
            onClick={() => setVisible((current) => !current)}
          >
            {visible ? 'Ocultar' : 'Mostrar'}
          </button>
        )}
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
