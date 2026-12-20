import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router'
import Alert from '../components/Alert.tsx'
import Button from '../components/Button.tsx'
import CatalogHeader from '../components/CatalogHeader.tsx'
import ShopLogo from '../components/ShopLogo.tsx'
import SimilarRecipes from '../components/SimilarRecipes.tsx'
import { useSession } from '../hooks/useSession.ts'
import { ApiError, resolveAssetUrl } from '../services/apiClient.ts'
import { getOffer } from '../services/offerService.ts'
import type { OfferDetail } from '../types/offer.ts'
import {
  formatOfferEnd,
  formatOfferPrice,
  formatOfferUnit,
} from '../utils/offerFormat.ts'
import styles from './OfferDetailPage.module.css'

type LoadState =
  | { status: 'loading' }
  | { status: 'ready'; offer: OfferDetail }
  | { status: 'not-found' }
  | { status: 'error' }

const LOAD_ERROR =
  'No pudimos cargar la oferta. Comprueba tu conexión e inténtalo de nuevo.'
const CLIENT_SUBTITLE =
  'Recomendadas según tu ubicación, tu nacionalidad y tus gustos.'
const VISITOR_SUBTITLE = 'Recetas del catálogo que contienen este ingrediente.'

function LeafIcon() {
  return (
    <svg
      className={styles.leaf}
      width="64"
      height="64"
      viewBox="0 0 40 40"
      aria-hidden="true"
    >
      <path
        d="M10 33c2-9 8-15 17-18M9.5 31C7 22 13 9 32 7.5c1 15-7 24-18 23.5"
        fill="none"
        stroke="currentColor"
        strokeWidth="2.2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

function ClockIcon() {
  return (
    <svg width="14" height="14" viewBox="0 0 16 16" aria-hidden="true">
      <circle
        cx="8"
        cy="8"
        r="6.25"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.5"
      />
      <path
        d="M8 4.5V8l2.5 1.5"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.5"
        strokeLinecap="round"
      />
    </svg>
  )
}

function TriangleIcon() {
  return (
    <svg width="24" height="24" viewBox="0 0 24 24" aria-hidden="true">
      <polygon points="12,3 22,20 2,20" fill="currentColor" />
    </svg>
  )
}

function BackLink() {
  return (
    <Link to="/offers" className={styles.backLink}>
      <span aria-hidden="true">←</span> Volver a Ofertas
    </Link>
  )
}

function OfferImage({ url }: { url: string | null }) {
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
        <LeafIcon />
      )}
    </div>
  )
}

function OfferContent({ offer }: { offer: OfferDetail }) {
  const { session } = useSession()
  const isClient = session?.rol === 'CLIENTE'
  const ingredient = offer.ingrediente.nombre

  return (
    <>
      <div className={styles.top}>
        <BackLink />
        <div className={styles.hero}>
          <OfferImage url={offer.imagenUrl} />
          <div className={styles.summary}>
            <span className={styles.badge}>Oferta</span>
            <h1 className={styles.title}>{ingredient}</h1>
            <p className={styles.price}>
              <span className={styles.amount}>
                {formatOfferPrice(offer.precioOfertado)}
              </span>{' '}
              <span className={styles.unit}>
                {formatOfferUnit(offer.unidadVenta)}
              </span>
            </p>
            <p className={styles.end}>
              <ClockIcon />
              <span>{formatOfferEnd(offer.fechaFin)}</span>
            </p>
            <div className={styles.shop}>
              <ShopLogo src={offer.comercio.logoUrl} size="medium" />
              <div className={styles.shopText}>
                <p className={styles.shopName}>{offer.comercio.nombre}</p>
                <p className={styles.shopAddress}>{offer.comercio.direccion}</p>
              </div>
            </div>
            <p className={styles.note}>
              El precio y la disponibilidad los declara el comercio. En la
              plataforma no se compra: acude al comercio para adquirir el
              producto.
            </p>
          </div>
        </div>
      </div>
      <SimilarRecipes
        recipes={offer.recetas}
        title={`Recetas con ${ingredient.toLocaleLowerCase('es')}`}
        subtitle={isClient ? CLIENT_SUBTITLE : VISITOR_SUBTITLE}
      />
    </>
  )
}

function NotAvailable() {
  return (
    <div className={styles.notAvailable}>
      <span className={styles.warningIcon}>
        <TriangleIcon />
      </span>
      <h1 className={styles.notAvailableTitle}>
        Esta oferta ya no está disponible
      </h1>
      <p className={styles.notAvailableText}>
        La oferta ha vencido o el comercio la ha retirado.
      </p>
      <Link to="/offers" className={styles.primaryLink}>
        Volver a Ofertas
      </Link>
    </div>
  )
}

function OfferView({ id }: { id: number }) {
  const [state, setState] = useState<LoadState>({ status: 'loading' })
  const [reloadCount, setReloadCount] = useState(0)

  useEffect(() => {
    let active = true
    getOffer(id)
      .then((offer) => {
        if (active) setState({ status: 'ready', offer })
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
    return <NotAvailable />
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
          Cargando oferta
        </p>
        <div className={styles.hero}>
          <div className={`${styles.media} ${styles.skeleton}`} />
          <div className={styles.summary}>
            <div className={`${styles.skeletonLine} ${styles.skeleton}`} />
            <div className={`${styles.skeletonText} ${styles.skeleton}`} />
            <div className={`${styles.skeletonShop} ${styles.skeleton}`} />
          </div>
        </div>
      </div>
    )
  }

  return <OfferContent offer={state.offer} />
}

export default function OfferDetailPage() {
  const { id } = useParams()
  const offerId = Number(id)
  const valid = Number.isSafeInteger(offerId) && offerId > 0

  return (
    <div className={styles.page}>
      <CatalogHeader />
      <main className={styles.main}>
        {valid ? <OfferView key={offerId} id={offerId} /> : <NotAvailable />}
      </main>
    </div>
  )
}
