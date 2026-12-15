import { useEffect, useRef, useState } from 'react'
import type { ReactNode } from 'react'
import {
  LngLatBounds,
  Map as MapLibreMap,
  Marker,
  setWorkerUrl,
} from 'maplibre-gl'
import type { GeoJSONSource } from 'maplibre-gl'
import workerUrl from 'maplibre-gl/dist/maplibre-gl-worker.mjs?url'
import 'maplibre-gl/dist/maplibre-gl.css'
import type { MapPoint, MapShop } from '../types/ingredientMap.ts'
import styles from './IngredientMap.module.css'

const API_KEY: string | undefined = import.meta.env.VITE_GEOAPIFY_API_KEY
const STYLE_URL = `https://maps.geoapify.com/v1/styles/positron/style.json?apiKey=${API_KEY}`
const RADIUS_SOURCE = 'radio-busqueda'
const EARTH_RADIUS_M = 6_371_008.8
const CIRCLE_STEPS = 64
const POPUP_WIDTH = 300
const POPUP_GAP = 28

setWorkerUrl(workerUrl)

type IngredientMapProps = {
  center: MapPoint | null
  radiusKm: number
  shops: MapShop[]
  selectedShopId: number | null
  onSelectShop: (shopId: number | null) => void
  onError: () => void
  popup?: ReactNode
  overlay?: ReactNode
  unavailable?: boolean
}

type PopupPosition = { left: number; top: number }

function circlePolygon(center: MapPoint, radiusKm: number) {
  const lat = (center.latitud * Math.PI) / 180
  const lon = (center.longitud * Math.PI) / 180
  const angular = (radiusKm * 1000) / EARTH_RADIUS_M
  const ring: [number, number][] = []
  for (let step = 0; step <= CIRCLE_STEPS; step++) {
    const bearing = (2 * Math.PI * step) / CIRCLE_STEPS
    const pointLat = Math.asin(
      Math.sin(lat) * Math.cos(angular) +
        Math.cos(lat) * Math.sin(angular) * Math.cos(bearing),
    )
    const pointLon =
      lon +
      Math.atan2(
        Math.sin(bearing) * Math.sin(angular) * Math.cos(lat),
        Math.cos(angular) - Math.sin(lat) * Math.sin(pointLat),
      )
    ring.push([(pointLon * 180) / Math.PI, (pointLat * 180) / Math.PI])
  }
  return {
    type: 'Feature' as const,
    properties: {},
    geometry: { type: 'Polygon' as const, coordinates: [ring] },
  }
}

function markerClass(shop: MapShop, selected: boolean): string {
  return [
    styles.marker,
    shop.reuneTodos ? styles.markerComplete : '',
    selected ? styles.markerSelected : '',
  ]
    .filter(Boolean)
    .join(' ')
}

export default function IngredientMap({
  center,
  radiusKm,
  shops,
  selectedShopId,
  onSelectShop,
  onError,
  popup,
  overlay,
  unavailable = false,
}: IngredientMapProps) {
  const containerRef = useRef<HTMLDivElement>(null)
  const mapRef = useRef<MapLibreMap | null>(null)
  const markersRef = useRef(new Map<number, Marker>())
  const userMarkerRef = useRef<Marker | null>(null)
  const boundsRef = useRef<LngLatBounds | null>(null)
  const onSelectRef = useRef(onSelectShop)
  const onErrorRef = useRef(onError)
  const [loaded, setLoaded] = useState(false)
  const [popupPosition, setPopupPosition] = useState<PopupPosition | null>(null)

  useEffect(() => {
    onSelectRef.current = onSelectShop
    onErrorRef.current = onError
  })

  useEffect(() => {
    const container = containerRef.current
    if (!container || unavailable) {
      return
    }
    if (!API_KEY) {
      onErrorRef.current()
      return
    }

    let ready = false
    const map = new MapLibreMap({
      container,
      style: STYLE_URL,
      center: [-3.7038, 40.4168],
      zoom: 5,
      attributionControl: false,
    })
    mapRef.current = map
    const markers = markersRef.current

    map.on('load', () => {
      ready = true
      map.addSource(RADIUS_SOURCE, {
        type: 'geojson',
        data: { type: 'FeatureCollection', features: [] },
      })
      map.addLayer({
        id: 'radio-relleno',
        type: 'fill',
        source: RADIUS_SOURCE,
        paint: { 'fill-color': '#ecf9dd', 'fill-opacity': 0.55 },
      })
      map.addLayer({
        id: 'radio-borde',
        type: 'line',
        source: RADIUS_SOURCE,
        paint: {
          'line-color': '#4a6d0e',
          'line-width': 2,
          'line-dasharray': [3, 2],
        },
      })
      setLoaded(true)
    })
    map.on('error', () => {
      if (!ready) onErrorRef.current()
    })
    map.on('click', () => onSelectRef.current(null))

    const observer = new ResizeObserver(() => {
      map.resize()
      if (boundsRef.current) {
        map.fitBounds(boundsRef.current, { padding: 32, duration: 0 })
      }
    })
    observer.observe(container)

    return () => {
      observer.disconnect()
      markers.forEach((marker) => marker.remove())
      markers.clear()
      userMarkerRef.current = null
      setLoaded(false)
      mapRef.current = null
      map.remove()
    }
  }, [unavailable])

  useEffect(() => {
    const map = mapRef.current
    if (!map || !loaded || !center) return

    const source = map.getSource<GeoJSONSource>(RADIUS_SOURCE)
    const circle = circlePolygon(center, radiusKm)
    source?.setData(circle)

    if (!userMarkerRef.current) {
      const dot = document.createElement('div')
      dot.className = styles.userDot
      userMarkerRef.current = new Marker({ element: dot })
    }
    userMarkerRef.current
      .setLngLat([center.longitud, center.latitud])
      .addTo(map)

    const bounds = new LngLatBounds()
    circle.geometry.coordinates[0].forEach((point) => bounds.extend(point))
    boundsRef.current = bounds
    map.fitBounds(bounds, { padding: 32, duration: 0 })
  }, [loaded, center, radiusKm])

  useEffect(() => {
    const map = mapRef.current
    if (!map || !loaded) return
    const markers = markersRef.current
    markers.forEach((marker) => marker.remove())
    markers.clear()

    shops.forEach((shop) => {
      const element = document.createElement('button')
      element.type = 'button'
      element.className = markerClass(shop, false)
      element.textContent = String(shop.numero)
      element.setAttribute(
        'aria-label',
        `Comercio ${shop.numero}: ${shop.nombre}${shop.reuneTodos ? ', reúne todos los ingredientes' : ''}`,
      )
      element.addEventListener('click', (event) => {
        event.stopPropagation()
        onSelectRef.current(shop.id)
      })
      const marker = new Marker({ element })
        .setLngLat([shop.longitud, shop.latitud])
        .addTo(map)
      markers.set(shop.id, marker)
    })
  }, [loaded, shops])

  useEffect(() => {
    shops.forEach((shop) => {
      const element = markersRef.current.get(shop.id)?.getElement()
      if (!element) return
      const selected = shop.id === selectedShopId
      element.className = markerClass(shop, selected)
      element.setAttribute('aria-pressed', String(selected))
    })
  }, [shops, selectedShopId, loaded])

  useEffect(() => {
    const map = mapRef.current
    const container = containerRef.current
    const shop = shops.find((item) => item.id === selectedShopId)
    if (!map || !loaded || !container || !shop || !popup) {
      return
    }

    function place() {
      if (!map || !container || !shop) return
      const point = map.project([shop.longitud, shop.latitud])
      const width = container.clientWidth
      const fitsRight = point.x + POPUP_GAP + POPUP_WIDTH <= width - 16
      const left = fitsRight
        ? point.x + POPUP_GAP
        : Math.max(16, point.x - POPUP_GAP - POPUP_WIDTH)
      const top = Math.max(
        16,
        Math.min(point.y - 40, container.clientHeight - 360),
      )
      setPopupPosition({ left, top })
    }

    place()
    map.on('move', place)
    return () => {
      map.off('move', place)
      setPopupPosition(null)
    }
  }, [loaded, shops, selectedShopId, popup])

  return (
    <div className={styles.wrapper}>
      {unavailable ? (
        <div className={`${styles.map} ${styles.unavailable}`}>
          <p>Mapa no disponible</p>
        </div>
      ) : (
        <div
          ref={containerRef}
          className={styles.map}
          role="region"
          aria-label="Mapa de comercios cercanos"
        />
      )}
      {overlay && <div className={styles.overlay}>{overlay}</div>}
      {popup && popupPosition && (
        <div
          className={styles.popup}
          style={{ left: popupPosition.left, top: popupPosition.top }}
        >
          {popup}
        </div>
      )}
      {!unavailable && (
        <ul className={styles.legend} aria-label="Leyenda del mapa">
          <li>
            <span className={styles.legendUser} aria-hidden="true" />
            Tu ubicación
          </li>
          <li>
            <span className={styles.legendShop} aria-hidden="true" />
            Comercio con ingredientes
          </li>
          <li>
            <span className={styles.legendComplete} aria-hidden="true" />
            Reúne todos los ingredientes
          </li>
        </ul>
      )}
      <p className={styles.attribution}>
        Powered by Geoapify · © OpenMapTiles · © OpenStreetMap contributors
      </p>
    </div>
  )
}
