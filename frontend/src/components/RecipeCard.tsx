import { useState } from 'react'
import { Link } from 'react-router'
import { resolveAssetUrl } from '../services/apiClient.ts'
import type { RecipeCard as RecipeCardData } from '../types/catalog.ts'
import { formatCost, formatRating } from '../utils/catalogFormat.ts'
import styles from './RecipeCard.module.css'

type RecipeCardProps = {
  recipe: RecipeCardData
  headingLevel?: 'h2' | 'h3'
}

function UtensilsIcon() {
  return (
    <svg
      className={styles.placeholderIcon}
      width="40"
      height="40"
      viewBox="0 0 40 40"
      aria-hidden="true"
    >
      <path
        d="M11 6v10a4 4 0 0 0 8 0V6M15 6v28M27 34V6c-3 0-5 4-5 10v6h5"
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

function StarIcon({ filled }: { filled: boolean }) {
  return (
    <svg
      className={styles.metaIcon}
      width="16"
      height="16"
      viewBox="0 0 20 20"
      aria-hidden="true"
    >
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

function ClockIcon() {
  return (
    <svg
      className={styles.metaIcon}
      width="16"
      height="16"
      viewBox="0 0 16 16"
      aria-hidden="true"
    >
      <circle
        cx="8"
        cy="8"
        r="6.25"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.4"
      />
      <path
        d="M8 4.5V8l2.5 1.5"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.4"
        strokeLinecap="round"
      />
    </svg>
  )
}

export default function RecipeCard({
  recipe,
  headingLevel = 'h2',
}: RecipeCardProps) {
  const Heading = headingLevel
  const [imageFailed, setImageFailed] = useState(false)
  const showImage = recipe.imagenUrl !== null && !imageFailed
  const rating = recipe.valoracionPromedio

  return (
    <article className={styles.card}>
      <div className={styles.media}>
        {showImage ? (
          <img
            className={styles.image}
            src={resolveAssetUrl(recipe.imagenUrl ?? '')}
            alt=""
            loading="lazy"
            onError={() => setImageFailed(true)}
          />
        ) : (
          <UtensilsIcon />
        )}
      </div>
      <div className={styles.body}>
        <Heading className={styles.name}>
          <Link to={`/recipes/${recipe.id}`} className={styles.link}>
            {recipe.nombre}
          </Link>
        </Heading>
        {recipe.descripcionCorta && (
          <p className={styles.description}>{recipe.descripcionCorta}</p>
        )}
        <div className={styles.meta}>
          {rating !== null ? (
            <span
              className={styles.metaItem}
              aria-label={`Valoración ${formatRating(rating)} de 5, ${recipe.numeroValoraciones} valoraciones`}
            >
              <StarIcon filled />
              {formatRating(rating)} ({recipe.numeroValoraciones})
            </span>
          ) : (
            <span className={styles.metaItem}>
              <StarIcon filled={false} />
              Sin valoraciones
            </span>
          )}
          {recipe.tiempoPreparacionMin !== null && (
            <span
              className={styles.metaItem}
              aria-label={`Tiempo de preparación ${recipe.tiempoPreparacionMin} minutos`}
            >
              <ClockIcon />
              {recipe.tiempoPreparacionMin} min
            </span>
          )}
        </div>
        <div className={styles.footer}>
          <span className={styles.country}>{recipe.pais.nombre}</span>
          <span className={styles.cost}>
            {recipe.costoEstimado !== null
              ? `Costo estimado ${formatCost(recipe.costoEstimado)}`
              : 'Costo no estimado'}
          </span>
        </div>
      </div>
    </article>
  )
}
