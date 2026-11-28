import { useId, useState } from 'react'
import type { InputHTMLAttributes } from 'react'
import styles from './TextField.module.css'

type TextFieldProps = InputHTMLAttributes<HTMLInputElement> & {
  label: string
}

export default function TextField({
  label,
  type = 'text',
  id,
  ...rest
}: TextFieldProps) {
  const generatedId = useId()
  const inputId = id ?? generatedId
  const [visible, setVisible] = useState(false)
  const isPassword = type === 'password'

  return (
    <div className={styles.field}>
      <label className={styles.label} htmlFor={inputId}>
        {label}
      </label>
      <div className={styles.box}>
        <input
          {...rest}
          id={inputId}
          className={styles.input}
          type={isPassword && visible ? 'text' : type}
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
    </div>
  )
}
