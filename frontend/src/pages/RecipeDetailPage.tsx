import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import Alert from '../components/Alert.tsx'
import Button from '../components/Button.tsx'
import CatalogHeader from '../components/CatalogHeader.tsx'
import CostCard from '../components/CostCard.tsx'
import RatingSelector from '../components/RatingSelector.tsx'
import SimilarRecipes from '../components/SimilarRecipes.tsx'
import { useSession } from '../hooks/useSession.ts'
import { buildAuthPath } from '../routes/paths.ts'
import { ApiError, resolveAssetUrl } from '../services/apiClient.ts'
import {
  getClientRecipeStatus,
  getRecipe,
  rateRecipe,
  saveRecipe,
} from '../services/recipeService.ts'
import type { ClientRecipeStatus, RecipeDetail } from '../types/recipe.ts'
import { formatRating } from '../utils/catalogFormat.ts'
import {
  formatQuantity,
  formatRatingCount,
  formatServings,
  splitSteps,
} from '../utils/recipeFormat.ts'
import styles from './RecipeDetailPage.module.css'

type LoadState =
  | { status: 'loading' }
  | { status: 'ready'; recipe: RecipeDetail }
  | { status: 'not-found' }
  | { status: 'error' }

type Notice = { variant: 'success' | 'error'; text: string }

const LOAD_ERROR =
  'No pudimos cargar la receta. Revisa tu conexión e inténtalo de nuevo.'
const EMPTY_STATUS: ClientRecipeStatus = { valoracion: null, copiaId: null }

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

function BackLink() {
  return (
    <Link to="/" className={styles.backLink}>
      <span aria-hidden="true">←</span> Volver al catálogo
    </Link>
  )
}

function RecipeImage({ url }: { url: string | null }) {
  const [failed, setFailed] = useState(false)

  return (
    <div className={styles.media}>
      {url !== null && !failed ? (
        <img
          className={styles.image}
          src={resolveAssetUrl(url)}
          alt=""
          onError={() => setFailed(true)}
        />
      ) : (
        <UtensilsIcon />
      )}
    </div>
  )
}

type ActionsProps = {
  recipe: RecipeDetail
  onRated: (average: number, count: number) => void
}

function VisitorActions() {
  const location = useLocation()
  const navigate = useNavigate()
  const loginPath = buildAuthPath('/login', location.pathname)

  return (
    <>
      <div className={styles.pair}>
        <Button
          type="button"
          variant="secondary"
          onClick={() => navigate(loginPath)}
        >
          Guardar
        </Button>
        <Button
          type="button"
          variant="secondary"
          onClick={() => navigate(loginPath)}
        >
          Valorar
        </Button>
      </div>
      <p className={styles.loginNote}>
        Inicia sesión para guardar o valorar. Al entrar volverás a esta receta.
      </p>
    </>
  )
}

function ClientActions({ recipe, onRated }: ActionsProps) {
  const [status, setStatus] = useState<ClientRecipeStatus | null>(null)
  const [notice, setNotice] = useState<Notice | null>(null)
  const [saving, setSaving] = useState(false)
  const [rating, setRating] = useState(false)

  useEffect(() => {
    let active = true
    getClientRecipeStatus(recipe.id)
      .then((result) => {
        if (active) setStatus(result)
      })
      .catch(() => {
        if (active) setStatus(EMPTY_STATUS)
      })
    return () => {
      active = false
    }
  }, [recipe.id])

  async function handleSave() {
    setSaving(true)
    setNotice(null)
    try {
      const copy = await saveRecipe(recipe.id)
      setStatus((current) => ({
        valoracion: current?.valoracion ?? null,
        copiaId: copy.copiaId,
      }))
      setNotice({
        variant: 'success',
        text: 'Receta guardada. La encuentras en Guardados.',
      })
    } catch (error) {
      setNotice({ variant: 'error', text: errorMessage(error) })
    } finally {
      setSaving(false)
    }
  }

  async function handleRate(score: number) {
    setRating(true)
    setNotice(null)
    try {
      const result = await rateRecipe(recipe.id, score)
      setStatus((current) => ({
        valoracion: result.puntuacion,
        copiaId: current?.copiaId ?? null,
      }))
      onRated(result.valoracionPromedio, result.numeroValoraciones)
      setNotice({
        variant: 'success',
        text: `Valoración guardada: ${result.puntuacion} de 5.`,
      })
    } catch (error) {
      setNotice({ variant: 'error', text: errorMessage(error) })
    } finally {
      setRating(false)
    }
  }

  const loaded = status !== null

  return (
    <>
      {notice && <Alert variant={notice.variant}>{notice.text}</Alert>}
      <MapButton recipeId={recipe.id} />
      {status?.copiaId != null ? (
        <Button type="button" variant="secondary" disabled>
          Ver en Guardados
        </Button>
      ) : (
        <Button
          type="button"
          variant="secondary"
          loading={saving}
          disabled={!loaded}
          onClick={() => void handleSave()}
        >
          Guardar
        </Button>
      )}
      <RatingSelector
        value={status?.valoracion ?? null}
        disabled={!loaded || rating}
        onRate={(score) => void handleRate(score)}
      />
    </>
  )
}

function MapButton({ recipeId }: { recipeId: number }) {
  return (
    <Link to={`/recipes/${recipeId}/map`} className={styles.mapLink}>
      Ver mapa de ingredientes
    </Link>
  )
}

function errorMessage(error: unknown): string {
  return error instanceof ApiError
    ? error.message
    : 'Error inesperado. Inténtalo de nuevo.'
}

function RecipeContent({
  recipe,
  onRated,
}: {
  recipe: RecipeDetail
  onRated: ActionsProps['onRated']
}) {
  const { session, status } = useSession()
  const isClient = session?.rol === 'CLIENTE'
  const isVisitor = status !== 'loading' && session === null
  const origin = recipe.municipio
    ? `${recipe.pais.nombre} · ${recipe.municipio.nombre}`
    : recipe.pais.nombre
  const steps = splitSteps(recipe.procedimiento)
  const rating = recipe.valoracionPromedio

  return (
    <>
      <div className={styles.top}>
        <BackLink />
        <div className={styles.hero}>
          <RecipeImage url={recipe.imagenUrl} />
          <div className={styles.summary}>
            <div className={styles.titleBlock}>
              <h1 className={styles.title}>{recipe.nombre}</h1>
              {recipe.descripcionCorta && (
                <p className={styles.description}>{recipe.descripcionCorta}</p>
              )}
            </div>
            <ul className={styles.facts} aria-label="Datos clave">
              {recipe.raciones !== null && (
                <li className={styles.tag}>
                  {formatServings(recipe.raciones)}
                </li>
              )}
              {recipe.tiempoPreparacionMin !== null && (
                <li className={styles.tag}>
                  {recipe.tiempoPreparacionMin} min
                </li>
              )}
              <li className={styles.tag}>{origin}</li>
            </ul>
            {rating !== null ? (
              <p className={styles.rating}>
                <StarIcon filled />
                <span className={styles.ratingValue}>
                  {formatRating(rating)}
                </span>
                <span className={styles.ratingCount}>
                  ({formatRatingCount(recipe.numeroValoraciones)})
                </span>
              </p>
            ) : (
              <p className={styles.rating}>
                <StarIcon filled={false} />
                <span className={styles.ratingCount}>Aún sin valoraciones</span>
              </p>
            )}
            <CostCard cost={recipe.costoEstimado} />
            <div className={styles.actions}>
              {isClient ? (
                <ClientActions recipe={recipe} onRated={onRated} />
              ) : (
                <>
                  <MapButton recipeId={recipe.id} />
                  {isVisitor && <VisitorActions />}
                </>
              )}
            </div>
          </div>
        </div>
      </div>

      <div className={styles.details}>
        <section className={styles.ingredients} aria-labelledby="ingredientes">
          <h2 id="ingredientes" className={styles.sectionTitle}>
            Ingredientes
          </h2>
          <ul className={styles.ingredientList}>
            {recipe.ingredientes.map((ingredient) => {
              const quantity = formatQuantity(ingredient)
              return (
                <li key={ingredient.id} className={styles.ingredient}>
                  <span className={styles.ingredientName}>
                    {ingredient.nombre}
                    {ingredient.estado === 'DESCONTINUADO' && (
                      <span className={styles.discontinued}>Descontinuado</span>
                    )}
                  </span>
                  {quantity && (
                    <span className={styles.quantity}>{quantity}</span>
                  )}
                </li>
              )
            })}
          </ul>
        </section>

        <div className={styles.steps}>
          <section aria-labelledby="procedimiento">
            <h2 id="procedimiento" className={styles.sectionTitle}>
              Procedimiento
            </h2>
            <ol className={styles.stepList}>
              {steps.map((step, index) => (
                <li key={index} className={styles.step}>
                  <span className={styles.stepNumber} aria-hidden="true">
                    {index + 1}
                  </span>
                  <span>{step}</span>
                </li>
              ))}
            </ol>
          </section>

          {recipe.categorias.length > 0 && (
            <section aria-labelledby="categorias">
              <h2 id="categorias" className={styles.sectionTitle}>
                Categorías
              </h2>
              <div className={styles.categoryGroups}>
                {recipe.categorias.map((category) => (
                  <div key={category.id} className={styles.categoryGroup}>
                    <h3 className={styles.categoryName}>{category.nombre}</h3>
                    <ul className={styles.tags}>
                      {category.opciones.map((option) => (
                        <li key={option.id} className={styles.tag}>
                          {option.nombre}
                        </li>
                      ))}
                    </ul>
                  </div>
                ))}
              </div>
            </section>
          )}
        </div>
      </div>

      <SimilarRecipes recipes={recipe.similares} />
    </>
  )
}

function RecipeView({ id }: { id: number }) {
  const [state, setState] = useState<LoadState>({ status: 'loading' })
  const [reloadCount, setReloadCount] = useState(0)

  useEffect(() => {
    let active = true
    getRecipe(id)
      .then((recipe) => {
        if (active) setState({ status: 'ready', recipe })
      })
      .catch((error: unknown) => {
        if (!active) return
        const notFound = error instanceof ApiError && error.status === 404
        setState({ status: notFound ? 'not-found' : 'error' })
      })
    return () => {
      active = false
    }
  }, [id, reloadCount])

  if (state.status === 'not-found') {
    return <NotFound />
  }

  if (state.status === 'error') {
    return (
      <div className={styles.top}>
        <BackLink />
        <div className={styles.loadError}>
          <Alert variant="error">{LOAD_ERROR}</Alert>
          <Button
            type="button"
            onClick={() => {
              setState({ status: 'loading' })
              setReloadCount((count) => count + 1)
            }}
          >
            Reintentar
          </Button>
        </div>
      </div>
    )
  }

  if (state.status === 'loading') {
    return (
      <div className={styles.top} aria-busy="true">
        <BackLink />
        <p className={styles.srOnly} role="status">
          Cargando receta
        </p>
        <div className={styles.hero}>
          <div className={`${styles.media} ${styles.skeleton}`} />
          <div className={styles.summary}>
            <div className={`${styles.skeletonLine} ${styles.skeleton}`} />
            <div className={`${styles.skeletonText} ${styles.skeleton}`} />
          </div>
        </div>
      </div>
    )
  }

  const recipe = state.recipe

  return (
    <RecipeContent
      recipe={recipe}
      onRated={(average, count) =>
        setState({
          status: 'ready',
          recipe: {
            ...recipe,
            valoracionPromedio: average,
            numeroValoraciones: count,
          },
        })
      }
    />
  )
}

function NotFound() {
  return (
    <div className={styles.notFound}>
      <h1 className={styles.title}>Esta receta ya no está disponible</h1>
      <p className={styles.notFoundText}>
        Puede que el enlace sea antiguo o que la receta se haya eliminado.
      </p>
      <Link to="/" className={styles.primaryLink}>
        Volver al catálogo
      </Link>
    </div>
  )
}

export default function RecipeDetailPage() {
  const { id } = useParams()
  const recipeId = Number(id)
  const valid = Number.isSafeInteger(recipeId) && recipeId > 0

  return (
    <div className={styles.page}>
      <CatalogHeader />
      <main className={styles.main}>
        {valid ? <RecipeView key={recipeId} id={recipeId} /> : <NotFound />}
      </main>
    </div>
  )
}
