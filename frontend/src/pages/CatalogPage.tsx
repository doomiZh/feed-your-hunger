import { useEffect, useMemo, useState } from 'react'
import Alert from '../components/Alert.tsx'
import Button from '../components/Button.tsx'
import CatalogFilters from '../components/CatalogFilters.tsx'
import CatalogHeader from '../components/CatalogHeader.tsx'
import EmptyState from '../components/EmptyState.tsx'
import FilterChip from '../components/FilterChip.tsx'
import FilterPanelDialog from '../components/FilterPanelDialog.tsx'
import RecipeCard from '../components/RecipeCard.tsx'
import RecipeCardSkeleton from '../components/RecipeCardSkeleton.tsx'
import SearchField from '../components/SearchField.tsx'
import SelectField from '../components/SelectField.tsx'
import { useSession } from '../hooks/useSession.ts'
import {
  getCategories,
  getClientOrigin,
  getRecipeCountries,
  getRecipes,
  toSearchParams,
} from '../services/catalogService.ts'
import type {
  Category,
  ClientOrigin,
  RecipeCard as RecipeCardData,
  RecipeCountry,
  RecipeSort,
} from '../types/catalog.ts'
import type { FilterState } from '../utils/catalogFilters.ts'
import {
  activeFilters,
  buildQuery,
  EMPTY_FILTERS,
  hasPriceFilter,
} from '../utils/catalogFilters.ts'
import styles from './CatalogPage.module.css'

type OriginState =
  { status: 'loading' } | { status: 'ready'; origin: ClientOrigin | null }

type LoadResult = { key: string; status: 'ready' | 'error' }

const QUERY_DELAY_MS = 300
const SKELETON_CARDS = [1, 2, 3]
const LOAD_ERROR =
  'No pudimos cargar las recetas. Revisa tu conexión e inténtalo de nuevo.'

function SearchIcon() {
  return (
    <svg width="40" height="40" viewBox="0 0 40 40" aria-hidden="true">
      <circle
        cx="20"
        cy="20"
        r="18.5"
        fill="none"
        stroke="var(--color-border-decorative)"
        strokeWidth="1.5"
      />
      <circle
        cx="18.5"
        cy="18.5"
        r="6"
        fill="none"
        stroke="var(--color-text-primary)"
        strokeWidth="1.6"
      />
      <path
        d="M23 23l4.5 4.5"
        stroke="var(--color-text-primary)"
        strokeWidth="1.6"
        strokeLinecap="round"
      />
    </svg>
  )
}

function FiltersIcon() {
  return (
    <svg width="20" height="20" viewBox="0 0 20 20" aria-hidden="true">
      <path
        d="M3 5h14M3 10h14M3 15h14"
        stroke="currentColor"
        strokeWidth="1.5"
        strokeLinecap="round"
      />
      <circle
        cx="7"
        cy="5"
        r="1.8"
        fill="var(--color-bg-surface)"
        stroke="currentColor"
        strokeWidth="1.5"
      />
      <circle
        cx="13"
        cy="10"
        r="1.8"
        fill="var(--color-bg-surface)"
        stroke="currentColor"
        strokeWidth="1.5"
      />
      <circle
        cx="9"
        cy="15"
        r="1.8"
        fill="var(--color-bg-surface)"
        stroke="currentColor"
        strokeWidth="1.5"
      />
    </svg>
  )
}

export default function CatalogPage() {
  const { status: sessionStatus, session } = useSession()
  const isClient = session?.rol === 'CLIENTE'

  const [originState, setOriginState] = useState<OriginState>({
    status: 'loading',
  })
  const [categories, setCategories] = useState<Category[]>([])
  const [countries, setCountries] = useState<RecipeCountry[]>([])
  const [searchInput, setSearchInput] = useState('')
  const [orden, setOrden] = useState<RecipeSort>('TENDENCIA')
  const [filters, setFilters] = useState<FilterState>(EMPTY_FILTERS)
  const [panelOpen, setPanelOpen] = useState(false)
  const [query, setQuery] = useState<string | null>(null)
  const [reloadCount, setReloadCount] = useState(0)
  const [result, setResult] = useState<LoadResult | null>(null)
  const [recipes, setRecipes] = useState<RecipeCardData[]>([])
  const [total, setTotal] = useState(0)
  const [page, setPage] = useState(0)
  const [loadingMore, setLoadingMore] = useState(false)
  const [loadMoreFailed, setLoadMoreFailed] = useState(false)

  const sessionReady = sessionStatus !== 'loading'
  const originReady =
    sessionReady && (!isClient || originState.status === 'ready')
  const origin =
    isClient && originState.status === 'ready' ? originState.origin : null

  useEffect(() => {
    getCategories()
      .then(setCategories)
      .catch(() => setCategories([]))
    getRecipeCountries()
      .then(setCountries)
      .catch(() => setCountries([]))
  }, [])

  useEffect(() => {
    if (!sessionReady || !isClient) {
      return
    }
    let cancelled = false
    getClientOrigin()
      .then((data) => {
        if (cancelled) return
        setOriginState({ status: 'ready', origin: data })
        setFilters((current) => ({
          ...current,
          miResidencia: data.residencia !== null,
          miNacionalidad: data.nacionalidad !== null,
        }))
      })
      .catch(() => {
        if (!cancelled) setOriginState({ status: 'ready', origin: null })
      })
    return () => {
      cancelled = true
    }
  }, [sessionReady, isClient])

  const nextQuery = useMemo(
    () =>
      toSearchParams(
        buildQuery(filters, origin, searchInput, orden),
      ).toString(),
    [filters, origin, searchInput, orden],
  )

  useEffect(() => {
    if (!originReady) {
      return
    }
    const timer = setTimeout(() => setQuery(nextQuery), QUERY_DELAY_MS)
    return () => clearTimeout(timer)
  }, [nextQuery, originReady])

  const requestKey = query === null ? null : `${query}|${reloadCount}`

  useEffect(() => {
    if (query === null || requestKey === null) {
      return
    }
    let cancelled = false
    getRecipes(query)
      .then((data) => {
        if (cancelled) return
        setRecipes(data.recetas)
        setTotal(data.total)
        setPage(data.pagina)
        setLoadMoreFailed(false)
        setResult({ key: requestKey, status: 'ready' })
      })
      .catch(() => {
        if (!cancelled) setResult({ key: requestKey, status: 'error' })
      })
    return () => {
      cancelled = true
    }
  }, [query, requestKey])

  const loading = result === null || result.key !== requestKey
  const failed = !loading && result.status === 'error'
  const ready = !loading && !failed
  const empty = ready && recipes.length === 0
  const hasMore = ready && recipes.length < total

  const chips = activeFilters(filters, origin)
  const priceActive = hasPriceFilter(filters)

  function clearAll() {
    setFilters(EMPTY_FILTERS)
    setSearchInput('')
  }

  async function loadMore() {
    if (query === null) return
    setLoadingMore(true)
    setLoadMoreFailed(false)
    try {
      const data = await getRecipes(query, page + 1)
      setRecipes((current) => [...current, ...data.recetas])
      setTotal(data.total)
      setPage(data.pagina)
    } catch {
      setLoadMoreFailed(true)
    } finally {
      setLoadingMore(false)
    }
  }

  return (
    <div className={styles.page}>
      <CatalogHeader />
      <div className={styles.layout}>
        <aside className={styles.sidebar} aria-labelledby="catalog-filters">
          <h2 className={styles.sidebarTitle} id="catalog-filters">
            Filtros
          </h2>
          <CatalogFilters
            value={filters}
            onChange={setFilters}
            categories={categories}
            countries={countries}
            origin={origin}
          />
        </aside>

        <main className={styles.main} aria-busy={loading || undefined}>
          <h1 className={styles.srOnly}>Catálogo de recetas</h1>
          <div className={styles.toolbar}>
            <div className={styles.search}>
              <SearchField
                label="Buscar receta por nombre"
                hideLabel
                placeholder="Buscar receta por nombre"
                value={searchInput}
                onChange={(event) => setSearchInput(event.target.value)}
              />
            </div>
            <Button
              type="button"
              variant="secondary"
              className={styles.filtersButton}
              onClick={() => setPanelOpen(true)}
            >
              <FiltersIcon />
              {chips.length > 0 ? `Filtros (${chips.length})` : 'Filtros'}
            </Button>
            <div className={styles.sort}>
              <SelectField
                label="Ordenar por"
                hideLabel
                value={orden}
                onChange={(event) => setOrden(event.target.value as RecipeSort)}
              >
                <option value="TENDENCIA">Tendencia</option>
              </SelectField>
            </div>
          </div>

          {chips.length > 0 && (
            <div className={styles.active}>
              <ul className={styles.chips} aria-label="Filtros activos">
                {chips.map((chip) => (
                  <li key={chip.key}>
                    <FilterChip
                      label={chip.label}
                      onRemove={() => setFilters(chip.remove(filters))}
                    />
                  </li>
                ))}
              </ul>
              <button
                type="button"
                className={styles.clearLink}
                onClick={clearAll}
              >
                Limpiar todos los filtros
              </button>
            </div>
          )}

          {priceActive && !failed && !empty && (
            <Alert variant="info">
              Con el filtro de precio no aparecen las recetas sin costo
              estimado.
            </Alert>
          )}

          {failed && (
            <div className={styles.error}>
              <Alert variant="error">{LOAD_ERROR}</Alert>
              <Button
                type="button"
                onClick={() => setReloadCount((count) => count + 1)}
              >
                Reintentar
              </Button>
            </div>
          )}

          {loading && (
            <ul className={styles.grid} aria-label="Cargando recetas">
              {SKELETON_CARDS.map((card) => (
                <li key={card}>
                  <RecipeCardSkeleton />
                </li>
              ))}
            </ul>
          )}

          {empty && (
            <EmptyState
              icon={<SearchIcon />}
              title="No hay recetas con esos filtros"
              text="Prueba a quitar algún filtro o a cambiar la búsqueda."
              action={
                <Button
                  type="button"
                  className={styles.emptyAction}
                  onClick={clearAll}
                >
                  Limpiar filtros
                </Button>
              }
            />
          )}

          {ready && recipes.length > 0 && (
            <ul className={styles.grid}>
              {recipes.map((recipe) => (
                <li key={recipe.id}>
                  <RecipeCard recipe={recipe} />
                </li>
              ))}
            </ul>
          )}

          {loadMoreFailed && <Alert variant="error">{LOAD_ERROR}</Alert>}

          {hasMore && (
            <Button
              type="button"
              variant="secondary"
              className={styles.loadMore}
              loading={loadingMore}
              onClick={() => void loadMore()}
            >
              Cargar más recetas
            </Button>
          )}
        </main>
      </div>

      {panelOpen && (
        <FilterPanelDialog
          initialValue={filters}
          categories={categories}
          countries={countries}
          origin={origin}
          onApply={(value) => {
            setFilters(value)
            setPanelOpen(false)
          }}
          onClose={() => setPanelOpen(false)}
        />
      )}
    </div>
  )
}
