import { useEffect, useId, useMemo, useRef } from 'react'
import type { ChangeEvent } from 'react'
import ErrorOctagon from './ErrorOctagon.tsx'
import ShopLogo from './ShopLogo.tsx'
import styles from './LogoPicker.module.css'

const LOGO_TYPES = ['image/png', 'image/jpeg', 'image/webp']
const LOGO_MAX_BYTES = 2 * 1024 * 1024
const LOGO_ERROR = 'Sube una imagen PNG, JPG o WebP de 2 MB como máximo.'

type LogoPickerProps = {
  currentUrl: string | null
  file: File | null
  error?: string
  disabled?: boolean
  onChange: (file: File | null, error?: string) => void
}

export default function LogoPicker({
  currentUrl,
  file,
  error,
  disabled = false,
  onChange,
}: LogoPickerProps) {
  const inputRef = useRef<HTMLInputElement>(null)
  const helpId = useId()
  const errorId = useId()
  const previewUrl = useMemo(
    () => (file ? URL.createObjectURL(file) : null),
    [file],
  )

  useEffect(() => {
    return () => {
      if (previewUrl) {
        URL.revokeObjectURL(previewUrl)
      }
    }
  }, [previewUrl])

  function handleChange(event: ChangeEvent<HTMLInputElement>) {
    const selected = event.target.files?.[0] ?? null
    event.target.value = ''
    if (selected === null) {
      return
    }
    if (!LOGO_TYPES.includes(selected.type) || selected.size > LOGO_MAX_BYTES) {
      onChange(null, LOGO_ERROR)
      return
    }
    onChange(selected)
  }

  return (
    <div className={styles.picker}>
      <ShopLogo src={previewUrl ?? currentUrl} size="large" />
      <div className={styles.data}>
        <input
          ref={inputRef}
          type="file"
          accept={LOGO_TYPES.join(',')}
          className={styles.input}
          tabIndex={-1}
          aria-hidden="true"
          onChange={handleChange}
        />
        <button
          type="button"
          className={styles.button}
          disabled={disabled}
          aria-describedby={error ? `${helpId} ${errorId}` : helpId}
          onClick={() => inputRef.current?.click()}
        >
          Subir logo
        </button>
        <p className={styles.help} id={helpId}>
          PNG, JPG o WebP, hasta 2 MB.
        </p>
        {error && (
          <p className={styles.error} id={errorId}>
            <ErrorOctagon className={styles.errorIcon} />
            <span>{error}</span>
          </p>
        )}
      </div>
    </div>
  )
}
