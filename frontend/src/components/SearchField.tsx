import { useId } from 'react'
import type { InputHTMLAttributes } from 'react'
import styles from './SearchField.module.css'

type SearchFieldProps = Omit<InputHTMLAttributes<HTMLInputElement>, 'type'> & {
  label: string
  hideLabel?: boolean
}

export default function SearchField({
  label,
  hideLabel = false,
  id,
  ...rest
}: SearchFieldProps) {
  const generatedId = useId()
  const inputId = id ?? generatedId

  return (
    <div className={styles.field}>
      <label
        className={hideLabel ? styles.labelHidden : styles.label}
        htmlFor={inputId}
      >
        {label}
      </label>
      <div className={styles.box}>
        <svg
          className={styles.icon}
          width="20"
          height="20"
          viewBox="0 0 20 20"
          aria-hidden="true"
        >
          <circle
            cx="8.5"
            cy="8.5"
            r="5.75"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.6"
          />
          <path
            d="M13 13 17 17"
            stroke="currentColor"
            strokeWidth="1.6"
            strokeLinecap="round"
          />
        </svg>
        <input {...rest} id={inputId} type="search" className={styles.input} />
      </div>
    </div>
  )
}
