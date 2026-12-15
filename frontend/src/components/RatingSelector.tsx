import { useId } from 'react'
import styles from './RatingSelector.module.css'

type RatingSelectorProps = {
  value: number | null
  disabled?: boolean
  onRate: (score: number) => void
}

const SCORES = [1, 2, 3, 4, 5]

function StarIcon({ filled }: { filled: boolean }) {
  return (
    <svg width="20" height="20" viewBox="0 0 20 20" aria-hidden="true">
      <path
        d="M10 1.8 12.5 7l5.7.7-4.2 3.9 1.1 5.6L10 14.4l-5.1 2.8L6 11.6 1.8 7.7 7.5 7z"
        fill={filled ? 'currentColor' : 'none'}
        stroke="currentColor"
        strokeWidth="1.4"
        strokeLinejoin="round"
      />
    </svg>
  )
}

export default function RatingSelector({
  value,
  disabled = false,
  onRate,
}: RatingSelectorProps) {
  const labelId = useId()
  const helpId = useId()

  return (
    <div className={styles.selector}>
      <p id={labelId} className={styles.label}>
        Tu valoración
      </p>
      <div
        className={styles.stars}
        role="group"
        aria-labelledby={labelId}
        aria-describedby={helpId}
      >
        {SCORES.map((score) => {
          const chosen = value !== null && score <= value
          return (
            <button
              key={score}
              type="button"
              className={
                chosen ? `${styles.star} ${styles.chosen}` : styles.star
              }
              aria-label={`${score} de 5`}
              aria-pressed={value === score}
              disabled={disabled}
              onClick={() => onRate(score)}
            >
              <StarIcon filled={chosen} />
              <span aria-hidden="true">{score}</span>
            </button>
          )
        })}
      </div>
      <p id={helpId} className={styles.help}>
        {value === null
          ? 'Aún no has valorado esta receta. Toca una estrella de 1 a 5.'
          : `Tu valoración actual: ${value} de 5. Toca otra estrella para cambiarla.`}
      </p>
    </div>
  )
}
