import { useEffect, useId, useRef, useState } from 'react'
import type { SyntheticEvent } from 'react'
import type { Category, ClientOrigin, RecipeCountry } from '../types/catalog.ts'
import type { FilterState } from '../utils/catalogFilters.ts'
import { EMPTY_FILTERS } from '../utils/catalogFilters.ts'
import Button from './Button.tsx'
import CatalogFilters from './CatalogFilters.tsx'
import styles from './FilterPanelDialog.module.css'

type FilterPanelDialogProps = {
  initialValue: FilterState
  categories: Category[]
  countries: RecipeCountry[]
  origin: ClientOrigin | null
  onApply: (value: FilterState) => void
  onClose: () => void
}

export default function FilterPanelDialog({
  initialValue,
  categories,
  countries,
  origin,
  onApply,
  onClose,
}: FilterPanelDialogProps) {
  const dialogRef = useRef<HTMLDialogElement>(null)
  const titleId = useId()
  const [draft, setDraft] = useState(initialValue)

  useEffect(() => {
    const dialog = dialogRef.current
    if (!dialog) {
      return
    }
    dialog.showModal()
    return () => dialog.close()
  }, [])

  function handleCancel(event: SyntheticEvent<HTMLDialogElement>) {
    event.preventDefault()
    onClose()
  }

  return (
    <dialog
      ref={dialogRef}
      className={styles.dialog}
      aria-labelledby={titleId}
      onCancel={handleCancel}
    >
      <div className={styles.header}>
        <h2 className={styles.title} id={titleId}>
          Filtros
        </h2>
        <button type="button" className={styles.close} onClick={onClose}>
          Cerrar ✕
        </button>
      </div>
      <div className={styles.content}>
        <CatalogFilters
          value={draft}
          onChange={setDraft}
          categories={categories}
          countries={countries}
          origin={origin}
        />
      </div>
      <div className={styles.footer}>
        <button
          type="button"
          className={styles.clear}
          onClick={() => setDraft(EMPTY_FILTERS)}
        >
          Limpiar filtros
        </button>
        <Button
          type="button"
          className={styles.apply}
          onClick={() => onApply(draft)}
        >
          Ver recetas
        </Button>
      </div>
    </dialog>
  )
}
