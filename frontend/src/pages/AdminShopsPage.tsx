import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router'
import AdminHeader from '../components/AdminHeader.tsx'
import Alert from '../components/Alert.tsx'
import Button from '../components/Button.tsx'
import MoreActionsMenu from '../components/MoreActionsMenu.tsx'
import type { MenuAction } from '../components/MoreActionsMenu.tsx'
import SearchField from '../components/SearchField.tsx'
import SelectField from '../components/SelectField.tsx'
import ShopLogo from '../components/ShopLogo.tsx'
import ShopStatusBadge from '../components/ShopStatusBadge.tsx'
import ShopStatusDialog from '../components/ShopStatusDialog.tsx'
import type { StatusChange } from '../components/ShopStatusDialog.tsx'
import { ApiError } from '../services/apiClient.ts'
import {
  deactivateShop,
  getShops,
  reactivateShop,
  suspendShop,
} from '../services/shopService.ts'
import type { ShopStatus } from '../types/auth.ts'
import type { ShopList, ShopSummary } from '../types/shop.ts'
import styles from './AdminShopsPage.module.css'

type Tab = 'current' | 'deactivated'
type StatusFilter = '' | 'ACTIVO' | 'SUSPENDIDO'

type LoadResult =
  | { key: string; status: 'ready'; data: ShopList }
  | { key: string; status: 'error' }

type PendingChange = { change: StatusChange; shop: ShopSummary }

const SEARCH_DELAY_MS = 300
const DATE_FORMAT = new Intl.DateTimeFormat('es-ES', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
})

function formatInventoryDate(value: string | null): string {
  return value === null ? 'Sin actualizar' : DATE_FORMAT.format(new Date(value))
}

function requestedStatus(
  tab: Tab,
  filter: StatusFilter,
): ShopStatus | undefined {
  if (tab === 'deactivated') {
    return 'BAJA'
  }
  return filter === '' ? undefined : filter
}

function EmptyState() {
  return (
    <div className={styles.empty}>
      <svg width="24" height="24" viewBox="0 0 24 24" aria-hidden="true">
        <circle
          cx="12"
          cy="12"
          r="9.25"
          fill="none"
          stroke="var(--status-info-icon)"
          strokeWidth="1.5"
        />
        <rect
          x="11.25"
          y="10.5"
          width="1.5"
          height="6.5"
          rx="0.75"
          fill="var(--status-info-icon)"
        />
        <circle cx="12" cy="7.75" r="1" fill="var(--status-info-icon)" />
      </svg>
      <p className={styles.emptyTitle}>Aún no hay comercios registrados</p>
      <p className={styles.emptyText}>
        Da de alta el primero para que aparezca en el mapa y publique ofertas.
      </p>
    </div>
  )
}

export default function AdminShopsPage() {
  const navigate = useNavigate()
  const [tab, setTab] = useState<Tab>('current')
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('')
  const [searchInput, setSearchInput] = useState('')
  const [search, setSearch] = useState('')
  const [reloadCount, setReloadCount] = useState(0)
  const [result, setResult] = useState<LoadResult | null>(null)
  const [lastData, setLastData] = useState<{
    deactivated: boolean
    data: ShopList
  } | null>(null)
  const [pending, setPending] = useState<PendingChange | null>(null)
  const [actionError, setActionError] = useState<string | null>(null)

  const estado = requestedStatus(tab, statusFilter)
  const buscar = tab === 'deactivated' ? '' : search.trim()
  const requestKey = `${estado ?? ''}|${buscar}|${reloadCount}`

  useEffect(() => {
    const timer = setTimeout(() => setSearch(searchInput), SEARCH_DELAY_MS)
    return () => clearTimeout(timer)
  }, [searchInput])

  useEffect(() => {
    let cancelled = false

    getShops({ estado, buscar })
      .then((data) => {
        if (!cancelled) {
          setResult({ key: requestKey, status: 'ready', data })
          setLastData({ deactivated: estado === 'BAJA', data })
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
  }, [estado, buscar, requestKey])

  const loading = result === null || result.key !== requestKey
  const failed = !loading && result.status === 'error'
  const current = result?.status === 'ready' ? result.data : null
  const counts = current ?? lastData?.data ?? null
  const sameTab = lastData?.deactivated === (tab === 'deactivated')
  const shops = loading
    ? sameTab
      ? (lastData?.data.comercios ?? [])
      : []
    : (current?.comercios ?? [])
  const deactivatedCount = counts?.dadosDeBaja ?? 0
  const noShopsYet =
    !loading &&
    !failed &&
    tab === 'current' &&
    counts?.activosYSuspendidos === 0
  const showFilters = tab === 'current' && !failed && !noShopsYet

  function reload() {
    setReloadCount((count) => count + 1)
  }

  function changeTab(next: Tab) {
    setActionError(null)
    setTab(next)
  }

  async function confirmChange() {
    if (pending === null) {
      return
    }
    const { change, shop } = pending
    if (change === 'suspension') {
      await suspendShop(shop.id)
    } else {
      await deactivateShop(shop.id)
    }
    setPending(null)
    reload()
  }

  async function reactivate(shop: ShopSummary) {
    setActionError(null)
    try {
      await reactivateShop(shop.id)
      reload()
    } catch (error) {
      setActionError(
        error instanceof ApiError
          ? error.message
          : 'Error inesperado. Inténtalo de nuevo.',
      )
    }
  }

  function requestChange(change: StatusChange, shop: ShopSummary) {
    setActionError(null)
    setPending({ change, shop })
  }

  function editPath(shop: ShopSummary) {
    return `/admin/shops/${shop.id}`
  }

  function menuActions(shop: ShopSummary): MenuAction[] {
    const toggle: MenuAction =
      shop.estado === 'SUSPENDIDO'
        ? { label: 'Reactivar comercio', onSelect: () => reactivate(shop) }
        : {
            label: 'Suspender comercio',
            onSelect: () => requestChange('suspension', shop),
          }
    return [
      toggle,
      {
        label: 'Dar de baja',
        onSelect: () => requestChange('deactivation', shop),
      },
    ]
  }

  function renderLinkActions(shop: ShopSummary) {
    return (
      <div className={styles.linkActions}>
        <button
          type="button"
          className={styles.actionLink}
          onClick={() => navigate(editPath(shop))}
        >
          Editar
        </button>
        {shop.estado === 'SUSPENDIDO' ? (
          <button
            type="button"
            className={styles.actionLink}
            onClick={() => reactivate(shop)}
          >
            Reactivar
          </button>
        ) : (
          <button
            type="button"
            className={styles.actionLink}
            onClick={() => requestChange('suspension', shop)}
          >
            Suspender
          </button>
        )}
        <button
          type="button"
          className={styles.actionLink}
          onClick={() => requestChange('deactivation', shop)}
        >
          Dar de baja
        </button>
      </div>
    )
  }

  function renderMenuActions(shop: ShopSummary) {
    return (
      <div className={styles.menuActions}>
        <button
          type="button"
          className={styles.actionLink}
          onClick={() => navigate(editPath(shop))}
        >
          Editar
        </button>
        <MoreActionsMenu
          appearance="link"
          label={`Más acciones de ${shop.nombre}`}
          actions={menuActions(shop)}
        />
      </div>
    )
  }

  function renderTable() {
    return (
      <div className={styles.tableWrapper}>
        <table className={styles.table}>
          <thead>
            <tr>
              <th scope="col">Comercio</th>
              <th scope="col" className={styles.addressColumn}>
                Dirección
              </th>
              <th scope="col">Estado</th>
              <th scope="col">
                <span className={styles.tabletOnly}>Inventario</span>
                <span className={styles.desktopOnly}>
                  Inventario actualizado
                </span>
              </th>
              <th scope="col">Acciones</th>
            </tr>
          </thead>
          <tbody>
            {shops.map((shop) => (
              <tr key={shop.id}>
                <td>
                  <div className={styles.shopCell}>
                    <ShopLogo src={shop.logoUrl} />
                    <div>
                      <p className={styles.shopName}>{shop.nombre}</p>
                      <p className={styles.shopAddressInline}>
                        {shop.direccion}
                      </p>
                    </div>
                  </div>
                </td>
                <td className={styles.addressColumn}>{shop.direccion}</td>
                <td>
                  <ShopStatusBadge status={shop.estado} />
                </td>
                <td className={styles.secondaryCell}>
                  {formatInventoryDate(shop.fechaUltimaActualizacion)}
                </td>
                <td>
                  {shop.estado === 'BAJA' ? (
                    <span className={styles.secondaryCell}>Solo consulta</span>
                  ) : (
                    <>
                      <div className={styles.desktopOnly}>
                        {renderLinkActions(shop)}
                      </div>
                      <div className={styles.tabletOnly}>
                        {renderMenuActions(shop)}
                      </div>
                    </>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    )
  }

  function renderCards() {
    return (
      <ul className={styles.cards}>
        {shops.map((shop) => (
          <li key={shop.id} className={styles.card}>
            <div className={styles.cardHeader}>
              <ShopLogo src={shop.logoUrl} />
              <p className={styles.shopName}>{shop.nombre}</p>
            </div>
            <div>
              <ShopStatusBadge status={shop.estado} />
            </div>
            <p className={styles.cardAddress}>{shop.direccion}</p>
            <p className={styles.cardInventory}>
              Inventario actualizado:{' '}
              {formatInventoryDate(shop.fechaUltimaActualizacion)}
            </p>
            {shop.estado !== 'BAJA' && (
              <div className={styles.cardActions}>
                <Button
                  type="button"
                  variant="secondary"
                  className={styles.editButton}
                  onClick={() => navigate(editPath(shop))}
                >
                  Editar
                </Button>
                <MoreActionsMenu
                  label={`Más acciones de ${shop.nombre}`}
                  actions={menuActions(shop)}
                />
              </div>
            )}
          </li>
        ))}
      </ul>
    )
  }

  return (
    <div className={styles.page}>
      <AdminHeader />
      <main className={styles.main} aria-busy={loading || undefined}>
        <div className={styles.heading}>
          <div className={styles.intro}>
            <h1 className={styles.title}>Comercios</h1>
            <p className={styles.subtitle}>
              Da de alta y gestiona los comercios de la plataforma.
            </p>
          </div>
          <Button
            type="button"
            className={styles.newButton}
            onClick={() => navigate('/admin/shops/new')}
          >
            Nuevo comercio
          </Button>
        </div>

        <div className={styles.tabs} role="tablist" aria-label="Comercios">
          <button
            type="button"
            role="tab"
            aria-selected={tab === 'current'}
            className={styles.tab}
            onClick={() => changeTab('current')}
          >
            Activos y suspendidos
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={tab === 'deactivated'}
            className={styles.tab}
            onClick={() => changeTab('deactivated')}
          >
            Dados de baja ({deactivatedCount})
          </button>
        </div>

        <section className={styles.panel} role="tabpanel">
          {tab === 'deactivated' && !failed && (
            <Alert variant="info">
              Lista interna: solo la ve el administrador. Un comercio dado de
              baja no puede iniciar sesión ni aparece en el mapa.
            </Alert>
          )}

          {showFilters && (
            <div className={styles.filters}>
              <div className={styles.searchFilter}>
                <SearchField
                  label="Buscar"
                  placeholder="Buscar comercio por nombre"
                  value={searchInput}
                  onChange={(event) => setSearchInput(event.target.value)}
                />
              </div>
              <div className={styles.statusFilter}>
                <SelectField
                  label="Estado"
                  value={statusFilter}
                  onChange={(event) =>
                    setStatusFilter(event.target.value as StatusFilter)
                  }
                >
                  <option value="">Todos (activo y suspendido)</option>
                  <option value="ACTIVO">Activo</option>
                  <option value="SUSPENDIDO">Suspendido</option>
                </SelectField>
              </div>
            </div>
          )}

          {actionError && <Alert variant="error">{actionError}</Alert>}

          {failed && (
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
              No pudimos cargar los comercios. Comprueba tu conexión e inténtalo
              de nuevo.
            </Alert>
          )}

          {noShopsYet && <EmptyState />}

          {!failed && shops.length > 0 && (
            <>
              <div className={styles.mobileOnly}>{renderCards()}</div>
              <div className={styles.wideOnly}>{renderTable()}</div>
            </>
          )}
        </section>
      </main>

      {pending && (
        <ShopStatusDialog
          change={pending.change}
          shopName={pending.shop.nombre}
          onConfirm={confirmChange}
          onClose={() => setPending(null)}
        />
      )}
    </div>
  )
}
