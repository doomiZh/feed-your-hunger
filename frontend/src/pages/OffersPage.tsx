import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import Alert from '../components/Alert.tsx'
import Button from '../components/Button.tsx'
import CatalogHeader from '../components/CatalogHeader.tsx'
import EmptyState from '../components/EmptyState.tsx'
import OfferCard from '../components/OfferCard.tsx'
import OfferCardSkeleton from '../components/OfferCardSkeleton.tsx'
import SelectField from '../components/SelectField.tsx'
import { getOffers } from '../services/offerService.ts'
import type { OfferCard as OfferCardData, OfferSort } from '../types/offer.ts'
import { OFFER_SORTS } from '../utils/offerFormat.ts'
import styles from './OffersPage.module.css'

type LoadResult = { key: string; status: 'ready' | 'error' }

const SKELETON_CARDS = [1, 2, 3, 4]
const LOAD_ERROR =
  'No pudimos cargar las ofertas. Comprueba tu conexión e inténtalo de nuevo.'

export default function OffersPage() {
  const [orden, setOrden] = useState<OfferSort>('TERMINA_ANTES')
  const [reloadCount, setReloadCount] = useState(0)
  const [result, setResult] = useState<LoadResult | null>(null)
  const [offers, setOffers] = useState<OfferCardData[]>([])
  const [total, setTotal] = useState(0)
  const [page, setPage] = useState(0)
  const [loadingMore, setLoadingMore] = useState(false)
  const [loadMoreFailed, setLoadMoreFailed] = useState(false)

  const requestKey = `${orden}|${reloadCount}`

  useEffect(() => {
    let cancelled = false
    getOffers(orden)
      .then((data) => {
        if (cancelled) return
        setOffers(data.ofertas)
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
  }, [orden, requestKey])

  const loading = result === null || result.key !== requestKey
  const failed = !loading && result.status === 'error'
  const ready = !loading && !failed
  const empty = ready && offers.length === 0
  const hasMore = ready && offers.length < total

  async function loadMore() {
    setLoadingMore(true)
    setLoadMoreFailed(false)
    try {
      const data = await getOffers(orden, page + 1)
      setOffers((current) => [...current, ...data.ofertas])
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
      <main className={styles.main} aria-busy={loading || undefined}>
        <div className={styles.top}>
          <div className={styles.intro}>
            <h1 className={styles.title}>Ofertas</h1>
            <p className={styles.subtitle}>
              Ofertas vigentes de los comercios de la plataforma.
            </p>
          </div>
          {!empty && (
            <div className={styles.sort}>
              <SelectField
                label="Ordenar por"
                value={orden}
                onChange={(event) => setOrden(event.target.value as OfferSort)}
              >
                {OFFER_SORTS.map((sort) => (
                  <option key={sort.value} value={sort.value}>
                    {sort.label}
                  </option>
                ))}
              </SelectField>
            </div>
          )}
        </div>

        {failed && (
          <Alert
            variant="error"
            action={
              <Button
                type="button"
                variant="secondary"
                className={styles.retryButton}
                onClick={() => setReloadCount((count) => count + 1)}
              >
                Reintentar
              </Button>
            }
          >
            {LOAD_ERROR}
          </Alert>
        )}

        {loading && (
          <ul className={styles.grid} aria-label="Cargando ofertas">
            {SKELETON_CARDS.map((card) => (
              <li key={card}>
                <OfferCardSkeleton />
              </li>
            ))}
          </ul>
        )}

        {empty && (
          <div className={styles.empty}>
            <EmptyState
              title="No hay ofertas vigentes ahora"
              text="Los comercios publican ofertas nuevas con frecuencia. Mientras tanto, puedes explorar las recetas del catálogo."
              action={
                <Link to="/" className={styles.primaryLink}>
                  Ir al catálogo
                </Link>
              }
            />
          </div>
        )}

        {ready && offers.length > 0 && (
          <ul className={styles.grid}>
            {offers.map((offer) => (
              <li key={offer.id}>
                <OfferCard offer={offer} />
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
            Cargar más ofertas
          </Button>
        )}
      </main>
    </div>
  )
}
