import { useState } from 'react'
import { Link } from 'react-router'
import { resolveAssetUrl } from '../services/apiClient.ts'
import type { OfferCard as OfferCardData } from '../types/offer.ts'
import {
  formatOfferEnd,
  formatOfferPrice,
  formatOfferUnit,
} from '../utils/offerFormat.ts'
import ShopLogo from './ShopLogo.tsx'
import styles from './OfferCard.module.css'

type OfferCardProps = {
  offer: OfferCardData
}

function LeafIcon() {
  return (
    <svg
      className={styles.leaf}
      width="40"
      height="40"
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
    <svg
      className={styles.clock}
      width="14"
      height="14"
      viewBox="0 0 16 16"
      aria-hidden="true"
    >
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

export default function OfferCard({ offer }: OfferCardProps) {
  const [imageFailed, setImageFailed] = useState(false)
  const showImage = offer.imagenUrl !== null && !imageFailed

  return (
    <article className={styles.card}>
      <div className={styles.media}>
        {showImage ? (
          <img
            className={styles.image}
            src={resolveAssetUrl(offer.imagenUrl ?? '')}
            alt=""
            loading="lazy"
            onError={() => setImageFailed(true)}
          />
        ) : (
          <LeafIcon />
        )}
      </div>
      <div className={styles.body}>
        <span className={styles.badge}>Oferta</span>
        <h2 className={styles.name}>
          <Link to={`/offers/${offer.id}`} className={styles.link}>
            {offer.ingrediente.nombre}
          </Link>
        </h2>
        <p className={styles.price}>
          <span className={styles.amount}>
            {formatOfferPrice(offer.precioOfertado)}
          </span>{' '}
          <span className={styles.unit}>
            {formatOfferUnit(offer.unidadVenta)}
          </span>
        </p>
        <div className={styles.footer}>
          <p className={styles.shop}>
            <ShopLogo src={offer.comercio.logoUrl} size="tiny" />
            <span>{offer.comercio.nombre}</span>
          </p>
          <p className={styles.end}>
            <ClockIcon />
            <span>{formatOfferEnd(offer.fechaFin)}</span>
          </p>
        </div>
      </div>
    </article>
  )
}
