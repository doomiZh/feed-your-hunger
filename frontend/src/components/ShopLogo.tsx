import { resolveAssetUrl } from '../services/apiClient.ts'
import styles from './ShopLogo.module.css'

type ShopLogoProps = {
  src: string | null
  size?: 'tiny' | 'small' | 'medium' | 'large'
}

export default function ShopLogo({ src, size = 'small' }: ShopLogoProps) {
  const className = `${styles.logo} ${styles[size]}`

  if (src === null) {
    return <span className={className} aria-hidden="true" />
  }

  const url = src.startsWith('blob:') ? src : resolveAssetUrl(src)
  return <img className={className} src={url} alt="" />
}
