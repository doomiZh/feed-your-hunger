import { useEffect, useState } from 'react'
import Alert from '../components/Alert.tsx'
import Button from '../components/Button.tsx'
import EmptyState from '../components/EmptyState.tsx'
import PriceField from '../components/PriceField.tsx'
import SavedIndicator from '../components/SavedIndicator.tsx'
import SearchField from '../components/SearchField.tsx'
import ShopHeader from '../components/ShopHeader.tsx'
import Switch from '../components/Switch.tsx'
import UnavailableConfirmDialog from '../components/UnavailableConfirmDialog.tsx'
import { ApiError } from '../services/apiClient.ts'
import {
  getInventory,
  updateInventoryItem,
} from '../services/inventoryService.ts'
import type {
  InventoryChange,
  InventoryItem,
  InventoryShop,
} from '../types/inventory.ts'
import {
  formatDateTime,
  formatDay,
  parsePrice,
  PRICE_PATTERN,
  toPriceText,
  unitLabel,
} from '../utils/inventoryFormat.ts'
import styles from './ShopInventoryPage.module.css'

type Draft = {
  disponible: boolean
  priceText: string
  error: string | null
}

type Row = Draft & {
  item: InventoryItem
  discontinued: boolean
  saved: boolean
}

type LoadResult = { key: string; status: 'ready' | 'error' }

type SaveFailure = { name: string; retry: () => void }

const SEARCH_DELAY_MS = 300
const SKELETON_ROWS = [1, 2, 3]
const PRICE_REQUIRED = 'Indica el precio para marcarlo como disponible'

function updatedText(item: InventoryItem): string {
  return item.fechaActualizacion === null
    ? 'Sin declarar'
    : formatDateTime(item.fechaActualizacion)
}

export default function ShopInventoryPage() {
  const [searchInput, setSearchInput] = useState('')
  const [search, setSearch] = useState('')
  const [onlyAvailable, setOnlyAvailable] = useState(false)
  const [reloadCount, setReloadCount] = useState(0)
  const [result, setResult] = useState<LoadResult | null>(null)
  const [shop, setShop] = useState<InventoryShop | null>(null)
  const [items, setItems] = useState<InventoryItem[]>([])
  const [total, setTotal] = useState(0)
  const [page, setPage] = useState(0)
  const [loadingMore, setLoadingMore] = useState(false)
  const [loadMoreFailed, setLoadMoreFailed] = useState(false)
  const [drafts, setDrafts] = useState<Record<number, Draft>>({})
  const [savedId, setSavedId] = useState<number | null>(null)
  const [saveFailure, setSaveFailure] = useState<SaveFailure | null>(null)
  const [confirming, setConfirming] = useState<InventoryItem | null>(null)

  const buscar = search.trim()
  const requestKey = `${buscar}|${onlyAvailable}|${reloadCount}`

  useEffect(() => {
    const timer = setTimeout(() => setSearch(searchInput), SEARCH_DELAY_MS)
    return () => clearTimeout(timer)
  }, [searchInput])

  useEffect(() => {
    let cancelled = false

    getInventory({ buscar, soloDisponibles: onlyAvailable })
      .then((data) => {
        if (!cancelled) {
          setShop(data.comercio)
          setItems(data.ingredientes)
          setTotal(data.total)
          setPage(data.pagina)
          setDrafts({})
          setLoadMoreFailed(false)
          setResult({ key: requestKey, status: 'ready' })
        }
      })
      .catch(() => {
        if (!cancelled) {
          setResult({ key: requestKey, status: 'error' })
        }
      })

    return () => {
      cancelled = true
    }
  }, [buscar, onlyAvailable, requestKey])

  const loading = result === null || result.key !== requestKey
  const failed = !loading && result.status === 'error'
  const ready = !loading && !failed
  const empty = ready && items.length === 0

  function reload() {
    setReloadCount((count) => count + 1)
  }

  function clearSearch() {
    setSearchInput('')
    setSearch('')
  }

  function setDraft(id: number, draft: Draft) {
    setDrafts((current) => ({ ...current, [id]: draft }))
  }

  function clearDraft(id: number) {
    setDrafts((current) => {
      const next = { ...current }
      delete next[id]
      return next
    })
  }

  function replaceItem(updated: InventoryItem) {
    setItems((current) =>
      current.map((item) => (item.id === updated.id ? updated : item)),
    )
  }

  function rowOf(item: InventoryItem): Row {
    const draft = drafts[item.id]
    return {
      item,
      disponible: draft?.disponible ?? item.disponible,
      priceText: draft?.priceText ?? toPriceText(item.precio),
      error: draft?.error ?? null,
      discontinued: item.estado === 'DESCONTINUADO',
      saved: savedId === item.id,
    }
  }

  async function save(previous: InventoryItem, change: InventoryChange) {
    setSaveFailure(null)
    setSavedId(null)
    clearDraft(previous.id)
    replaceItem({
      ...previous,
      disponible: change.disponible,
      precio: change.precio ?? previous.precio,
    })

    try {
      const updated = await updateInventoryItem(previous.id, change)
      replaceItem(updated.ingrediente)
      setShop((current) =>
        current === null
          ? current
          : {
              ...current,
              fechaUltimaActualizacion: updated.fechaUltimaActualizacion,
            },
      )
      setSavedId(previous.id)
    } catch (error) {
      replaceItem(previous)
      if (error instanceof ApiError && error.errores.precio) {
        setDraft(previous.id, {
          disponible: change.disponible,
          priceText: toPriceText(change.precio),
          error: error.errores.precio,
        })
        return
      }
      setSaveFailure({
        name: previous.nombre,
        retry: () => void save(previous, change),
      })
    }
  }

  function handleToggle(item: InventoryItem, next: boolean) {
    const row = rowOf(item)
    if (!next) {
      if (!item.disponible) {
        clearDraft(item.id)
        return
      }
      if (item.ofertaVigenteHasta !== null) {
        setConfirming(item)
        return
      }
      void save(item, { disponible: false, precio: null })
      return
    }

    const price = parsePrice(row.priceText)
    if (price === null) {
      setDraft(item.id, {
        disponible: true,
        priceText: row.priceText,
        error: PRICE_REQUIRED,
      })
      return
    }
    void save(item, { disponible: true, precio: price })
  }

  function handlePriceChange(item: InventoryItem, text: string) {
    if (!PRICE_PATTERN.test(text)) {
      return
    }
    const row = rowOf(item)
    setDraft(item.id, {
      disponible: row.disponible,
      priceText: text,
      error: null,
    })
  }

  function handlePriceCommit(item: InventoryItem) {
    const row = rowOf(item)
    if (!row.disponible) {
      return
    }
    const price = parsePrice(row.priceText)
    if (price === null) {
      setDraft(item.id, { ...row, error: PRICE_REQUIRED })
      return
    }
    if (item.disponible && item.precio === price) {
      clearDraft(item.id)
      return
    }
    void save(item, { disponible: true, precio: price })
  }

  function confirmUnavailable() {
    if (confirming === null) {
      return
    }
    const item = confirming
    setConfirming(null)
    void save(item, { disponible: false, precio: null })
  }

  async function loadMore() {
    setLoadingMore(true)
    setLoadMoreFailed(false)
    try {
      const data = await getInventory({
        buscar,
        soloDisponibles: onlyAvailable,
        pagina: page + 1,
      })
      setItems((current) => [
        ...current,
        ...data.ingredientes.filter(
          (next) => !current.some((item) => item.id === next.id),
        ),
      ])
      setShop(data.comercio)
      setTotal(data.total)
      setPage(data.pagina)
    } catch {
      setLoadMoreFailed(true)
    } finally {
      setLoadingMore(false)
    }
  }

  function renderSwitch(row: Row) {
    return (
      <Switch
        checked={row.disponible}
        label={row.disponible ? 'Disponible' : 'No disponible'}
        accessibleLabel={`Disponibilidad de ${row.item.nombre}`}
        disabled={row.discontinued && !row.disponible}
        onChange={(next) => handleToggle(row.item, next)}
      />
    )
  }

  function renderPrice(row: Row, hideLabel: boolean) {
    const unit = unitLabel(row.item.unidad)
    return (
      <PriceField
        label={
          hideLabel
            ? `Precio de ${row.item.nombre} por ${unit}`
            : `Precio por ${unit}`
        }
        hideLabel={hideLabel}
        unit={unit}
        value={row.priceText}
        error={row.error}
        onChange={(text) => handlePriceChange(row.item, text)}
        onCommit={() => handlePriceCommit(row.item)}
      />
    )
  }

  function renderDiscontinuedTag() {
    return <span className={styles.discontinuedTag}>Descontinuado</span>
  }

  function renderOfferTag(row: Row, short: boolean) {
    if (row.item.ofertaVigenteHasta === null) {
      return null
    }
    const date = formatDay(row.item.ofertaVigenteHasta)
    if (!short) {
      return (
        <span className={styles.offerTag}>Oferta vigente hasta el {date}</span>
      )
    }
    return (
      <span className={styles.offerTag}>
        <span className={styles.tabletOnly}>Oferta hasta el {date}</span>
        <span className={styles.desktopOnly}>
          Oferta vigente hasta el {date}
        </span>
      </span>
    )
  }

  function renderCards(rows: Row[]) {
    return (
      <ul className={styles.cards}>
        {rows.map((row) => (
          <li key={row.item.id} className={styles.card}>
            <div className={styles.cardHeader}>
              <p className={styles.ingredientName}>{row.item.nombre}</p>
              {row.discontinued && renderDiscontinuedTag()}
            </div>
            {renderOfferTag(row, false)}
            {renderSwitch(row)}
            {row.discontinued && !row.disponible ? (
              <p className={styles.note}>
                Ingrediente descontinuado: no se puede declarar disponible.
              </p>
            ) : (
              row.disponible && renderPrice(row, false)
            )}
            <div className={styles.cardFooter}>
              <p className={styles.note}>
                {row.item.fechaActualizacion === null
                  ? 'Sin declarar'
                  : `Actualizado el ${updatedText(row.item)}`}
              </p>
              {row.saved && <SavedIndicator />}
            </div>
          </li>
        ))}
      </ul>
    )
  }

  function renderTable(rows: Row[]) {
    return (
      <div className={styles.tableWrapper}>
        <table className={styles.table}>
          <thead>
            <tr>
              <th scope="col">Ingrediente</th>
              <th scope="col" className={styles.unitColumn}>
                Unidad
              </th>
              <th scope="col">Disponibilidad</th>
              <th scope="col">Precio</th>
              <th scope="col">Actualizado</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((row) => (
              <tr key={row.item.id}>
                <td>
                  <div className={styles.ingredientCell}>
                    <div className={styles.nameLine}>
                      <span className={styles.ingredientName}>
                        {row.item.nombre}
                      </span>
                      {row.discontinued && renderDiscontinuedTag()}
                    </div>
                    {renderOfferTag(row, true)}
                  </div>
                </td>
                <td className={`${styles.unitColumn} ${styles.secondary}`}>
                  {unitLabel(row.item.unidad)}
                </td>
                <td>{renderSwitch(row)}</td>
                <td className={styles.priceCell}>
                  {row.discontinued ? (
                    <span className={styles.muted}>No aplica</span>
                  ) : row.disponible ? (
                    renderPrice(row, true)
                  ) : (
                    <span aria-label="Sin precio">—</span>
                  )}
                </td>
                <td>
                  <div className={styles.updatedCell}>
                    <span className={styles.secondary}>
                      {updatedText(row.item)}
                    </span>
                    {row.saved && <SavedIndicator />}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    )
  }

  function renderSkeleton() {
    return (
      <ul className={styles.cards} aria-hidden="true">
        {SKELETON_ROWS.map((key) => (
          <li key={key} className={styles.card}>
            <span className={`${styles.bar} ${styles.barShort}`} />
            <span className={`${styles.bar} ${styles.barSwitch}`} />
            <span className={`${styles.bar} ${styles.barField}`} />
            <span className={`${styles.bar} ${styles.barNote}`} />
          </li>
        ))}
      </ul>
    )
  }

  function renderEmpty() {
    if (buscar !== '') {
      return (
        <EmptyState
          title={`Ningún ingrediente coincide con «${buscar}»`}
          text="Revisa la escritura o prueba con otro nombre."
          action={
            <Button
              type="button"
              variant="secondary"
              className={styles.emptyAction}
              onClick={clearSearch}
            >
              Borrar búsqueda
            </Button>
          }
        />
      )
    }
    if (onlyAvailable) {
      return (
        <EmptyState
          title="Aún no has declarado ingredientes disponibles"
          text="Desactiva el filtro y activa el interruptor de los ingredientes que vendes."
          action={
            <Button
              type="button"
              variant="secondary"
              className={styles.emptyAction}
              onClick={() => setOnlyAvailable(false)}
            >
              Ver todos los ingredientes
            </Button>
          }
        />
      )
    }
    return null
  }

  const rows = items.map(rowOf)

  return (
    <div className={styles.page}>
      <ShopHeader shopName={shop?.nombre} />
      <main className={styles.main} aria-busy={loading || undefined}>
        <div className={styles.intro}>
          <h1 className={styles.title}>Inventario</h1>
          {shop && (
            <p className={styles.subtitle}>
              {shop.nombre}
              {shop.fechaUltimaActualizacion !== null &&
                ` · Última actualización: ${formatDateTime(shop.fechaUltimaActualizacion)}`}
            </p>
          )}
          <p className={styles.hint}>Los cambios se guardan al instante.</p>
        </div>

        {shop?.estado === 'SUSPENDIDO' && (
          <Alert variant="warning">
            Tu comercio está suspendido. No apareces en el mapa ni puedes
            publicar ofertas. Conservas este panel y las incidencias.
          </Alert>
        )}

        {saveFailure && (
          <Alert
            variant="error"
            action={
              <Button
                type="button"
                variant="secondary"
                className={styles.retryButton}
                onClick={saveFailure.retry}
              >
                Reintentar
              </Button>
            }
          >
            No se pudo guardar el cambio en «{saveFailure.name}». Se ha
            restaurado el valor anterior.
          </Alert>
        )}

        {failed ? (
          <Alert
            variant="error"
            action={
              <Button
                type="button"
                variant="secondary"
                className={styles.retryButton}
                onClick={reload}
              >
                Reintentar
              </Button>
            }
          >
            No pudimos cargar tu inventario. Comprueba tu conexión e inténtalo
            de nuevo.
          </Alert>
        ) : (
          <>
            <div className={styles.filters}>
              <div className={styles.search}>
                <SearchField
                  label="Buscar ingrediente"
                  placeholder="Buscar ingrediente"
                  hideLabel
                  value={searchInput}
                  onChange={(event) => setSearchInput(event.target.value)}
                />
              </div>
              <Switch
                checked={onlyAvailable}
                label="Solo disponibles"
                onChange={setOnlyAvailable}
              />
              {!empty && (
                <p className={styles.count} aria-live="polite">
                  {loading
                    ? 'Cargando ingredientes…'
                    : `Mostrando ${items.length} de ${total} ingredientes`}
                </p>
              )}
            </div>

            {loading && renderSkeleton()}

            {empty && renderEmpty()}

            {ready && rows.length > 0 && (
              <>
                <div className={styles.mobileOnly}>{renderCards(rows)}</div>
                <div className={styles.wideOnly}>{renderTable(rows)}</div>
              </>
            )}

            {loadMoreFailed && (
              <Alert
                variant="error"
                action={
                  <Button
                    type="button"
                    variant="secondary"
                    className={styles.retryButton}
                    onClick={loadMore}
                  >
                    Reintentar
                  </Button>
                }
              >
                No pudimos cargar tu inventario. Comprueba tu conexión e
                inténtalo de nuevo.
              </Alert>
            )}

            {ready && items.length < total && !loadMoreFailed && (
              <Button
                type="button"
                variant="secondary"
                loading={loadingMore}
                onClick={loadMore}
              >
                Cargar más ingredientes
              </Button>
            )}
          </>
        )}
      </main>

      {confirming && confirming.ofertaVigenteHasta !== null && (
        <UnavailableConfirmDialog
          ingredientName={confirming.nombre}
          offerEndDate={formatDay(confirming.ofertaVigenteHasta)}
          onConfirm={confirmUnavailable}
          onClose={() => setConfirming(null)}
        />
      )}
    </div>
  )
}
