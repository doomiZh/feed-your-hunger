import { useEffect, useRef } from 'react'
import { Map as MapLibreMap, Marker, setWorkerUrl } from 'maplibre-gl'
import workerUrl from 'maplibre-gl/dist/maplibre-gl-worker.mjs?url'
import 'maplibre-gl/dist/maplibre-gl.css'
import styles from './LocationMap.module.css'

const API_KEY: string | undefined = import.meta.env.VITE_GEOAPIFY_API_KEY
const ZOOM = 16

setWorkerUrl(workerUrl)

type LocationMapProps = {
  latitud: number
  longitud: number
}

export default function LocationMap({ latitud, longitud }: LocationMapProps) {
  const containerRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    const container = containerRef.current
    if (!container || !API_KEY) {
      return
    }

    const map = new MapLibreMap({
      container,
      style: `https://maps.geoapify.com/v1/styles/positron/style.json?apiKey=${API_KEY}`,
      center: [longitud, latitud],
      zoom: ZOOM,
      attributionControl: false,
    })

    const pin = document.createElement('div')
    pin.className = styles.pin
    new Marker({ element: pin }).setLngLat([longitud, latitud]).addTo(map)

    return () => map.remove()
  }, [latitud, longitud])

  return (
    <figure className={styles.figure}>
      <div
        ref={containerRef}
        className={styles.map}
        role="img"
        aria-label="Ubicación del comercio en el mapa"
      />
      <figcaption className={styles.attribution}>
        Powered by Geoapify · © OpenStreetMap contributors
      </figcaption>
    </figure>
  )
}
