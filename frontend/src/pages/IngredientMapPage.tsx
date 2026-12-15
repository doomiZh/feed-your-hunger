import { useEffect, useState, useSyncExternalStore } from 'react'
import type { FormEvent } from 'react'
import { Link, useParams } from 'react-router'
import Alert from '../components/Alert.tsx'
import Button from '../components/Button.tsx'
import CatalogHeader from '../components/CatalogHeader.tsx'
import IngredientMap from '../components/IngredientMap.tsx'
import SelectField from '../components/SelectField.tsx'
import TextField from '../components/TextField.tsx'
import { useSession } from '../hooks/useSession.ts'
import { ApiError } from '../services/apiClient.ts'
import {
  getClientResidence,
  getNearbyShops,
  searchLocation,
} from '../services/ingredientMapService.ts'
import { getRecipe } from '../services/recipeService.ts'
import type {
  IngredientMapData,
  MapIngredient,
  MapPoint,
  MapShop,
  ResidenceLocation,
} from '../types/ingredientMap.ts'
import type { RecipeDetail } from '../types/recipe.ts'
import {
  formatCompleteShops,
  formatDistance,
  formatGathersAll,
  formatLocatedSummary,
  formatShopCount,
  formatUnitPrice,
  formatUpdated,
} from '../utils/mapFormat.ts'
import { formatQuantity, formatServings } from '../utils/recipeFormat.ts'
import styles from './IngredientMapPage.module.css'

type LocationSource = 'current' | 'residence' | 'manual'

type LocationState =
  | { status: 'locating' }
  | { status: 'needs-input' }
  | { status: 'ready'; source: LocationSource; point: MapPoint; label?: string }

type MapResult =
  | { key: string; status: 'ready'; data: IngredientMapData }
  | { key: string; status: 'error' }

type RecipeState =
  | { status: 'loading' }
  | { status: 'ready'; recipe: RecipeDetail }
  | { status: 'not-found' }
  | { status: 'error' }

const DEFAULT_RADII = [3, 5, 7, 10]
const DEFAULT_RADIUS = 5
const POPUP_PRICES = 3
const DESKTOP_QUERY = '(min-width: 1200px)'
const MAP_ERROR = 'No pudimos cargar el mapa. La receta sigue disponible.'
const DATA_ERROR =
  'No pudimos buscar los comercios cercanos. La receta sigue disponible.'
const GEOLOCATION_TIMEOUT_MS = 10_000

function subscribeDesktop(onChange: () => void) {
  const query = window.matchMedia(DESKTOP_QUERY)
  query.addEventListener('change', onChange)
  return () => query.removeEventListener('change', onChange)
}

function useIsDesktop(): boolean {
  return useSyncExternalStore(
    subscribeDesktop,
    () => window.matchMedia(DESKTOP_QUERY).matches,
  )
}

function currentPosition(): Promise<MapPoint> {
  return new Promise((resolve, reject) => {
    if (!('geolocation' in navigator)) {
      reject(new Error('Sin geolocalización'))
      return
    }
    navigator.geolocation.getCurrentPosition(
      (position) =>
        resolve({
          latitud: position.coords.latitude,
          longitud: position.coords.longitude,
        }),
      reject,
      { timeout: GEOLOCATION_TIMEOUT_MS, maximumAge: 60_000 },
    )
  })
}

function errorMessage(error: unknown): string {
  return error instanceof ApiError
    ? error.message
    : 'Error inesperado. Inténtalo de nuevo.'
}

function Chevron({ open }: { open: boolean }) {
  return (
    <svg
      className={open ? styles.chevronOpen : styles.chevron}
      width="20"
      height="20"
      viewBox="0 0 20 20"
      aria-hidden="true"
    >
      <path
        d="M5 7.5 10 12.5 15 7.5"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

function ShopBadge({ shop }: { shop: MapShop }) {
  return (
    <span
      className={shop.reuneTodos ? styles.badgeComplete : styles.badge}
      aria-hidden="true"
    >
      {shop.numero}
    </span>
  )
}

function ShopCard({
  shop,
  price,
  locatable,
  onSelect,
}: {
  shop: MapShop
  price: string
  locatable: number
  onSelect: () => void
}) {
  return (
    <li>
      <button type="button" className={styles.shopCard} onClick={onSelect}>
        <ShopBadge shop={shop} />
        <span className={styles.shopCardBody}>
          <span className={styles.shopCardTop}>
            <span className={styles.shopName}>{shop.nombre}</span>
            <span className={styles.shopPrice}>{price}</span>
          </span>
          <span className={styles.shopMeta}>
            {shop.direccion} · {formatDistance(shop.distanciaMetros)}
          </span>
          <span className={styles.shopUpdated}>
            {formatUpdated(shop.fechaUltimaActualizacion)}
          </span>
          {shop.reuneTodos && (
            <span className={styles.gathersText}>
              {formatGathersAll(locatable)}
            </span>
          )}
        </span>
      </button>
    </li>
  )
}

function IngredientRow({
  ingredient,
  shopsById,
  locatable,
  open,
  onToggle,
  onSelectShop,
}: {
  ingredient: MapIngredient
  shopsById: Map<number, MapShop>
  locatable: number
  open: boolean
  onToggle: () => void
  onSelectShop: (id: number) => void
}) {
  if (ingredient.estado === 'DESCONTINUADO') {
    return (
      <li className={styles.ingredient}>
        <div className={styles.ingredientHeader}>
          <span className={styles.ingredientText}>
            <span className={styles.ingredientName}>{ingredient.nombre}</span>
            <span className={styles.ingredientMeta}>
              Ingrediente descontinuado
            </span>
          </span>
          <span className={styles.chip}>No localizable</span>
        </div>
      </li>
    )
  }

  if (ingredient.comercios.length === 0) {
    return (
      <li className={styles.ingredient}>
        <div className={styles.ingredientHeader}>
          <span className={styles.ingredientText}>
            <span className={styles.ingredientName}>{ingredient.nombre}</span>
            <span className={styles.ingredientMeta}>
              Sin comercios cercanos
            </span>
          </span>
        </div>
      </li>
    )
  }

  const cheapest = ingredient.comercios[0].precio
  const panelId = `ingrediente-${ingredient.id}`

  return (
    <li className={styles.ingredient}>
      <button
        type="button"
        className={styles.ingredientToggle}
        aria-expanded={open}
        aria-controls={panelId}
        onClick={onToggle}
      >
        <span className={styles.ingredientText}>
          <span className={styles.ingredientName}>{ingredient.nombre}</span>
          <span className={styles.ingredientMeta}>
            {formatShopCount(ingredient.comercios.length)} · desde{' '}
            {formatUnitPrice(cheapest, ingredient.unidadVenta)}
          </span>
        </span>
        <Chevron open={open} />
      </button>
      {open && (
        <ul id={panelId} className={styles.shopCards}>
          {ingredient.comercios.map((offer) => {
            const shop = shopsById.get(offer.comercioId)
            if (!shop) return null
            return (
              <ShopCard
                key={shop.id}
                shop={shop}
                price={formatUnitPrice(offer.precio, ingredient.unidadVenta)}
                locatable={locatable}
                onSelect={() => onSelectShop(shop.id)}
              />
            )
          })}
        </ul>
      )}
    </li>
  )
}

function CompleteIndicator({ data }: { data: IngredientMapData }) {
  if (data.comerciosCompletos === 0) return null
  return (
    <p className={styles.complete}>
      <span className={styles.completeIcon} aria-hidden="true" />
      {formatCompleteShops(
        data.comerciosCompletos,
        data.ingredientesLocalizables,
      )}
    </p>
  )
}

function ShopPrices({ shop, limit }: { shop: MapShop; limit?: number }) {
  const visible = limit ? shop.precios.slice(0, limit) : shop.precios
  const hidden = shop.precios.length - visible.length
  return (
    <>
      <ul className={styles.priceList}>
        {visible.map((price) => (
          <li key={price.ingredienteId} className={styles.priceRow}>
            <span>{price.nombre}</span>
            <span className={styles.priceValue}>
              {formatUnitPrice(price.precio, price.unidadVenta)}
            </span>
          </li>
        ))}
      </ul>
      {hidden > 0 && (
        <p className={styles.moreIngredients}>
          + {hidden} {hidden === 1 ? 'ingrediente más' : 'ingredientes más'}
        </p>
      )}
    </>
  )
}

function ShopDetail({
  shop,
  locatable,
  onBack,
}: {
  shop: MapShop
  locatable: number
  onBack: () => void
}) {
  return (
    <div className={styles.detail}>
      <button type="button" className={styles.textButton} onClick={onBack}>
        <span aria-hidden="true">←</span> Ingredientes
      </button>
      <div>
        <h2 className={styles.detailTitle}>{shop.nombre}</h2>
        <p className={styles.detailMeta}>
          {shop.direccion} · {formatDistance(shop.distanciaMetros)}
        </p>
        <p className={styles.shopUpdated}>
          {formatUpdated(shop.fechaUltimaActualizacion)}
        </p>
      </div>
      {shop.reuneTodos && (
        <p className={styles.gathersTag}>{formatGathersAll(locatable)}</p>
      )}
      <h3 className={styles.detailSubtitle}>En este comercio</h3>
      <ShopPrices shop={shop} />
    </div>
  )
}

function ShopPopup({
  shop,
  locatable,
  onClose,
}: {
  shop: MapShop
  locatable: number
  onClose: () => void
}) {
  return (
    <section className={styles.popup} aria-label={shop.nombre}>
      <div className={styles.popupHeader}>
        <ShopBadge shop={shop} />
        <h2 className={styles.popupTitle}>{shop.nombre}</h2>
        <button
          type="button"
          className={styles.closeButton}
          aria-label="Cerrar"
          onClick={onClose}
        >
          ×
        </button>
      </div>
      <p className={styles.shopMeta}>
        {shop.direccion} · {formatDistance(shop.distanciaMetros)}
      </p>
      <p className={styles.shopUpdated}>
        {formatUpdated(shop.fechaUltimaActualizacion)}
      </p>
      {shop.reuneTodos && (
        <p className={styles.gathersTag}>{formatGathersAll(locatable)}</p>
      )}
      <ShopPrices shop={shop} limit={POPUP_PRICES} />
    </section>
  )
}

function RecipeIngredients({ recipe }: { recipe: RecipeDetail }) {
  return (
    <section
      className={styles.listSection}
      aria-labelledby="ingredientes-receta"
    >
      <div className={styles.sectionHeading}>
        <h2 id="ingredientes-receta" className={styles.sectionTitle}>
          Ingredientes de la receta
        </h2>
        <p className={styles.sectionMeta}>
          {recipe.raciones !== null
            ? `${recipe.nombre} · ${formatServings(recipe.raciones)}`
            : recipe.nombre}
        </p>
      </div>
      <ul className={styles.ingredients}>
        {recipe.ingredientes.map((ingredient) => {
          const discontinued = ingredient.estado === 'DESCONTINUADO'
          return (
            <li key={ingredient.id} className={styles.ingredient}>
              <div className={styles.ingredientHeader}>
                <span className={styles.ingredientText}>
                  <span className={styles.ingredientName}>
                    {ingredient.nombre}
                  </span>
                  <span className={styles.ingredientMeta}>
                    {discontinued
                      ? 'Ingrediente descontinuado'
                      : (formatQuantity(ingredient) ?? 'Al gusto')}
                  </span>
                </span>
                {discontinued && (
                  <span className={styles.chip}>No localizable</span>
                )}
              </div>
            </li>
          )
        })}
      </ul>
    </section>
  )
}

function LocationForm({
  onFound,
  onUseCurrent,
}: {
  onFound: (point: MapPoint, label: string) => void
  onUseCurrent: () => void
}) {
  const [text, setText] = useState('')
  const [fieldError, setFieldError] = useState<string | undefined>()
  const [formError, setFormError] = useState<string | null>(null)
  const [searching, setSearching] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const value = text.trim()
    if (!value) {
      setFieldError('Escribe una zona o una dirección.')
      return
    }
    setSearching(true)
    setFieldError(undefined)
    setFormError(null)
    try {
      const point = await searchLocation(value)
      onFound(point, value)
    } catch (error) {
      if (error instanceof ApiError && error.errores.direccion) {
        setFieldError(error.errores.direccion)
      } else {
        setFormError(errorMessage(error))
      }
    } finally {
      setSearching(false)
    }
  }

  return (
    <form
      className={styles.locationForm}
      onSubmit={(e) => void handleSubmit(e)}
      noValidate
    >
      <h2 className={styles.sectionTitle}>Indica dónde buscar</h2>
      <p className={styles.formText}>
        Sin tu ubicación no podemos mostrar los comercios cercanos. Escribe una
        zona o una dirección.
      </p>
      {formError && <Alert variant="error">{formError}</Alert>}
      <TextField
        label="Zona o dirección"
        placeholder="Ej. Delicias, Zaragoza"
        autoComplete="street-address"
        value={text}
        error={fieldError}
        onChange={(event) => setText(event.target.value)}
      />
      <Button type="submit" loading={searching}>
        Buscar comercios
      </Button>
      <Button type="button" variant="secondary" onClick={onUseCurrent}>
        Usar mi ubicación
      </Button>
    </form>
  )
}

function NotFound() {
  return (
    <div className={styles.notFound}>
      <h1 className={styles.title}>Esta receta ya no está disponible</h1>
      <p className={styles.formText}>
        Puede que el enlace sea antiguo o que la receta se haya eliminado.
      </p>
      <Link to="/" className={styles.primaryLink}>
        Volver al catálogo
      </Link>
    </div>
  )
}

function MapView({ recipeId }: { recipeId: number }) {
  const { session, status: sessionStatus } = useSession()
  const isClient = session?.rol === 'CLIENTE'
  const isDesktop = useIsDesktop()

  const [recipeState, setRecipeState] = useState<RecipeState>({
    status: 'loading',
  })
  const [residence, setResidence] = useState<ResidenceLocation | null>(null)
  const [location, setLocation] = useState<LocationState>({
    status: 'locating',
  })
  const [residenceNotice, setResidenceNotice] = useState(false)
  const [radiusKm, setRadiusKm] = useState<number | undefined>()
  const [mapResult, setMapResult] = useState<MapResult | null>(null)
  const [reloadCount, setReloadCount] = useState(0)
  const [mapFailed, setMapFailed] = useState(false)
  const [mapKey, setMapKey] = useState(0)
  const [selectedShopId, setSelectedShopId] = useState<number | null>(null)
  const [expanded, setExpanded] = useState<Set<number> | null>(null)

  useEffect(() => {
    let active = true
    getRecipe(recipeId)
      .then((recipe) => {
        if (active) setRecipeState({ status: 'ready', recipe })
      })
      .catch((error: unknown) => {
        if (!active) return
        const notFound = error instanceof ApiError && error.status === 404
        setRecipeState({ status: notFound ? 'not-found' : 'error' })
      })
    return () => {
      active = false
    }
  }, [recipeId])

  async function locate(knownResidence: ResidenceLocation | null) {
    setLocation({ status: 'locating' })
    setResidenceNotice(false)
    try {
      const point = await currentPosition()
      setLocation({ status: 'ready', source: 'current', point })
    } catch {
      if (knownResidence) {
        setLocation({
          status: 'ready',
          source: 'residence',
          point: knownResidence,
        })
        setResidenceNotice(true)
      } else {
        setLocation({ status: 'needs-input' })
      }
    }
  }

  useEffect(() => {
    if (sessionStatus === 'loading') return
    let active = true
    const residenceRequest = isClient
      ? getClientResidence().catch(() => null)
      : Promise.resolve(null)
    void residenceRequest.then(async (found) => {
      if (!active) return
      setResidence(found)
      setLocation({ status: 'locating' })
      try {
        const point = await currentPosition()
        if (active) setLocation({ status: 'ready', source: 'current', point })
      } catch {
        if (!active) return
        if (found) {
          setLocation({ status: 'ready', source: 'residence', point: found })
          setResidenceNotice(true)
        } else {
          setLocation({ status: 'needs-input' })
        }
      }
    })
    return () => {
      active = false
    }
  }, [sessionStatus, isClient])

  const point = location.status === 'ready' ? location.point : null

  const requestKey = point
    ? `${point.latitud},${point.longitud},${radiusKm ?? ''},${reloadCount}`
    : null

  useEffect(() => {
    if (!point || requestKey === null) return
    let active = true
    getNearbyShops(recipeId, point, radiusKm)
      .then((data) => {
        if (!active) return
        setMapResult({ key: requestKey, status: 'ready', data })
        setSelectedShopId((selected) =>
          data.comercios.some((shop) => shop.id === selected) ? selected : null,
        )
      })
      .catch(() => {
        if (active) setMapResult({ key: requestKey, status: 'error' })
      })
    return () => {
      active = false
    }
  }, [recipeId, point, radiusKm, requestKey])

  if (recipeState.status === 'not-found') {
    return <NotFound />
  }

  const recipe = recipeState.status === 'ready' ? recipeState.recipe : null
  const loadingShops = requestKey !== null && mapResult?.key !== requestKey
  const data = mapResult?.status === 'ready' ? mapResult.data : null
  const shopsReady = !loadingShops && mapResult?.status === 'ready'
  const radii = data?.radiosKm ?? DEFAULT_RADII
  const radius = radiusKm ?? data?.radioKm ?? DEFAULT_RADIUS
  const shops = data?.comercios ?? []
  const shopsById = new Map(shops.map((shop) => [shop.id, shop]))
  const selectedShop =
    selectedShopId !== null ? (shopsById.get(selectedShopId) ?? null) : null
  const recipeName = data?.receta.nombre ?? recipe?.nombre ?? ''
  const dataFailed = !loadingShops && mapResult?.status === 'error'
  const showError = mapFailed || dataFailed

  const defaultExpanded = new Set<number>()
  const firstWithShops = data?.ingredientes.find(
    (ingredient) => ingredient.comercios.length > 0,
  )
  if (firstWithShops) defaultExpanded.add(firstWithShops.id)
  const openIngredients = expanded ?? defaultExpanded

  function toggleIngredient(id: number) {
    const next = new Set(openIngredients)
    if (next.has(id)) next.delete(id)
    else next.add(id)
    setExpanded(next)
  }

  function handleLocationChange(value: string) {
    if (value === 'current') {
      void locate(residence)
    } else if (value === 'residence' && residence) {
      setResidenceNotice(false)
      setLocation({ status: 'ready', source: 'residence', point: residence })
    } else if (value === 'manual') {
      setResidenceNotice(false)
      setLocation({ status: 'needs-input' })
    }
  }

  function retry() {
    if (mapFailed) {
      setMapFailed(false)
      setMapKey((key) => key + 1)
    }
    if (dataFailed) setReloadCount((count) => count + 1)
  }

  const locationValue =
    location.status === 'ready'
      ? location.source
      : location.status === 'needs-input'
        ? 'manual'
        : 'current'
  const manualLabel =
    location.status === 'ready' && location.source === 'manual'
      ? `Zona: ${location.label ?? ''}`
      : 'Indica una zona o dirección'
  const nextRadius = radii.find((value) => value > radius)

  let overlay = null
  if (showError) {
    overlay = (
      <Alert
        variant="error"
        action={
          <Button type="button" variant="secondary" onClick={retry}>
            Reintentar
          </Button>
        }
      >
        {mapFailed ? MAP_ERROR : DATA_ERROR}
      </Alert>
    )
  } else if (shopsReady && shops.length === 0) {
    overlay = (
      <Alert
        variant="info"
        action={
          nextRadius !== undefined && (
            <button
              type="button"
              className={styles.alertLink}
              onClick={() => setRadiusKm(nextRadius)}
            >
              Ampliar el radio de búsqueda
            </button>
          )
        }
      >
        Ningún comercio a {radius} km tiene ingredientes de esta receta.
      </Alert>
    )
  }

  let panelContent
  if (location.status === 'needs-input') {
    panelContent = (
      <LocationForm
        onFound={(found, label) =>
          setLocation({
            status: 'ready',
            source: 'manual',
            point: found,
            label,
          })
        }
        onUseCurrent={() => void locate(residence)}
      />
    )
  } else if (dataFailed) {
    panelContent = recipe ? <RecipeIngredients recipe={recipe} /> : null
  } else if (!data) {
    panelContent = (
      <p className={styles.loading} role="status">
        {location.status === 'locating'
          ? 'Buscando tu ubicación…'
          : 'Buscando comercios cercanos…'}
      </p>
    )
  } else if (selectedShop && !isDesktop) {
    panelContent = (
      <ShopDetail
        shop={selectedShop}
        locatable={data.ingredientesLocalizables}
        onBack={() => setSelectedShopId(null)}
      />
    )
  } else {
    panelContent = (
      <section
        className={styles.listSection}
        aria-labelledby="ingredientes-mapa"
        aria-busy={loadingShops}
      >
        <div className={styles.sectionHeading}>
          <h2 id="ingredientes-mapa" className={styles.sectionTitle}>
            Ingredientes
          </h2>
          <p className={styles.sectionMeta}>
            {formatLocatedSummary(
              data.ingredientesLocalizados,
              data.ingredientes.length,
              data.radioKm,
            )}
          </p>
        </div>
        <CompleteIndicator data={data} />
        <ul className={styles.ingredients}>
          {data.ingredientes.map((ingredient) => (
            <IngredientRow
              key={ingredient.id}
              ingredient={ingredient}
              shopsById={shopsById}
              locatable={data.ingredientesLocalizables}
              open={openIngredients.has(ingredient.id)}
              onToggle={() => toggleIngredient(ingredient.id)}
              onSelectShop={setSelectedShopId}
            />
          ))}
        </ul>
      </section>
    )
  }

  return (
    <div className={styles.layout}>
      <div className={styles.controls}>
        <Link to={`/recipes/${recipeId}`} className={styles.backLink}>
          <span aria-hidden="true">←</span> Volver a la receta
        </Link>
        <div className={styles.titleBlock}>
          <h1 className={styles.title}>Dónde conseguir los ingredientes</h1>
          {recipeName && <p className={styles.recipeName}>{recipeName}</p>}
        </div>
        {residenceNotice && residence && (
          <Alert
            variant="info"
            action={
              <button
                type="button"
                className={styles.alertLink}
                onClick={() => handleLocationChange('manual')}
              >
                Cambiar ubicación
              </button>
            }
          >
            No pudimos usar tu ubicación. Usamos la residencia de tu perfil:{' '}
            {residence.municipio}.
          </Alert>
        )}
        <div className={styles.selectors}>
          <div className={styles.locationSelect}>
            <SelectField
              label="Ubicación"
              value={locationValue}
              onChange={(event) => handleLocationChange(event.target.value)}
            >
              <option value="current">Tu ubicación actual</option>
              {residence && (
                <option value="residence">
                  Residencia de tu perfil: {residence.municipio}
                </option>
              )}
              <option value="manual">{manualLabel}</option>
            </SelectField>
          </div>
          <div className={styles.radiusSelect}>
            <SelectField
              label="Radio"
              value={radius}
              onChange={(event) => setRadiusKm(Number(event.target.value))}
            >
              {radii.map((value) => (
                <option key={value} value={value}>
                  {value} km
                </option>
              ))}
            </SelectField>
          </div>
        </div>
      </div>

      <div className={styles.mapArea}>
        <IngredientMap
          key={mapKey}
          center={point}
          radiusKm={data?.radioKm ?? radius}
          shops={shops}
          selectedShopId={selectedShopId}
          onSelectShop={setSelectedShopId}
          onError={() => setMapFailed(true)}
          unavailable={mapFailed}
          overlay={overlay}
          popup={
            isDesktop && selectedShop && data ? (
              <ShopPopup
                shop={selectedShop}
                locatable={data.ingredientesLocalizables}
                onClose={() => setSelectedShopId(null)}
              />
            ) : undefined
          }
        />
      </div>

      <div className={styles.sheet}>
        <span className={styles.handle} aria-hidden="true" />
        {panelContent}
      </div>
    </div>
  )
}

export default function IngredientMapPage() {
  const { id } = useParams()
  const recipeId = Number(id)
  const valid = Number.isSafeInteger(recipeId) && recipeId > 0

  return (
    <div className={styles.page}>
      <CatalogHeader />
      <main className={styles.main}>
        {valid ? <MapView key={recipeId} recipeId={recipeId} /> : <NotFound />}
      </main>
    </div>
  )
}
