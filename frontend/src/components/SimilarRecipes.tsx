import { useId } from 'react'
import type { RecipeCard as RecipeCardData } from '../types/catalog.ts'
import RecipeCard from './RecipeCard.tsx'
import styles from './SimilarRecipes.module.css'

type SimilarRecipesProps = {
  recipes: RecipeCardData[]
  title?: string
  subtitle?: string
}

export default function SimilarRecipes({
  recipes,
  title = 'Recetas similares',
  subtitle = 'Hasta seis recetas con características parecidas.',
}: SimilarRecipesProps) {
  const titleId = useId()

  if (recipes.length === 0) {
    return null
  }

  return (
    <section className={styles.section} aria-labelledby={titleId}>
      <div className={styles.heading}>
        <h2 id={titleId} className={styles.title}>
          {title}
        </h2>
        <p className={styles.subtitle}>{subtitle}</p>
      </div>
      <ul className={styles.row}>
        {recipes.map((recipe) => (
          <li key={recipe.id} className={styles.item}>
            <RecipeCard recipe={recipe} headingLevel="h3" />
          </li>
        ))}
      </ul>
    </section>
  )
}
