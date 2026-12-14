import { lazy, Suspense, useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import AdminHeader from '../components/AdminHeader.tsx'
import Alert from '../components/Alert.tsx'
import Button from '../components/Button.tsx'
import LogoPicker from '../components/LogoPicker.tsx'
import ShopStatusBadge from '../components/ShopStatusBadge.tsx'
import ShopStatusDialog from '../components/ShopStatusDialog.tsx'
import type { StatusChange } from '../components/ShopStatusDialog.tsx'
import TextField from '../components/TextField.tsx'
import { ApiError } from '../services/apiClient.ts'
import type { FieldErrors } from '../services/apiClient.ts'
import {
  deactivateShop,
  getShop,
  reactivateShop,
  suspendShop,
  updateShop,
  uploadShopLogo,
} from '../services/shopService.ts'
import type { ShopDetail } from '../types/shop.ts'
import styles from './AdminShopFormPage.module.css'

const LocationMap = lazy(() => import('../components/LocationMap.tsx'))

const UNEXPECTED_ERROR = 'Error inesperado. Inténtalo de nuevo.'
const DEACTIVATED_MESSAGE =
  'Este comercio está dado de baja y no se puede editar.'

type LoadState =
  | { id: number; status: 'ready'; shop: ShopDetail }
  | { id: number; status: 'error'; message: string }

function errorMessage(error: unknown): string {
  return error instanceof ApiError ? error.message : UNEXPECTED_ERROR
}

type EditFormProps = {
  initial: ShopDetail
}

function EditForm({ initial }: EditFormProps) {
  const navigate = useNavigate()
  const [shop, setShop] = useState(initial)
  const [nombre, setNombre] = useState(initial.nombre)
  const [direccion, setDireccion] = useState(initial.direccion)
  const [logo, setLogo] = useState<File | null>(null)
  const [logoError, setLogoError] = useState<string | undefined>()
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [pendingChange, setPendingChange] = useState<StatusChange | null>(null)
  const [reactivating, setReactivating] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSaving(true)
    setError(null)
    setFieldErrors({})

    try {
      await updateShop(shop.id, { nombre, direccion })
    } catch (caught) {
      if (
        caught instanceof ApiError &&
        Object.keys(caught.errores).length > 0
      ) {
        setFieldErrors(caught.errores)
      } else {
        setError(errorMessage(caught))
      }
      setSaving(false)
      return
    }

    if (logo !== null) {
      try {
        setShop(await uploadShopLogo(shop.id, logo))
        setLogo(null)
      } catch (caught) {
        if (caught instanceof ApiError && caught.errores.logo) {
          setLogoError(caught.errores.logo)
        } else {
          setError(errorMessage(caught))
        }
        setSaving(false)
        return
      }
    }

    await navigate('/admin/shops')
  }

  async function confirmChange() {
    if (pendingChange === 'deactivation') {
      await deactivateShop(shop.id)
      setPendingChange(null)
      await navigate('/admin/shops')
      return
    }
    setShop(await suspendShop(shop.id))
    setPendingChange(null)
  }

  async function reactivate() {
    setReactivating(true)
    setError(null)
    try {
      setShop(await reactivateShop(shop.id))
    } catch (caught) {
      setError(errorMessage(caught))
    } finally {
      setReactivating(false)
    }
  }

  return (
    <form className={styles.form} onSubmit={handleSubmit} noValidate>
      <Link to="/admin/shops" className={styles.back}>
        ← Volver a Comercios
      </Link>
      <h1 className={styles.title}>Editar comercio</h1>
      {error && <Alert variant="error">{error}</Alert>}

      <div className={styles.columns}>
        <div className={styles.column}>
          <div className={`${styles.group} ${styles.order1}`}>
            <TextField
              label="Correo de la cuenta"
              type="email"
              value={shop.correo}
              hint="El correo de la cuenta no se edita aquí."
              disabled
              readOnly
            />
            <TextField
              label="Nombre del comercio"
              name="nombre"
              autoComplete="off"
              value={nombre}
              error={fieldErrors.nombre}
              onChange={(event) => setNombre(event.target.value)}
            />
            <TextField
              label="Dirección"
              name="direccion"
              autoComplete="off"
              hint="Si la cambias, se vuelve a ubicar en el mapa."
              value={direccion}
              error={fieldErrors.direccion}
              onChange={(event) => setDireccion(event.target.value)}
            />
          </div>
          <div className={`${styles.group} ${styles.order3}`}>
            <LogoPicker
              currentUrl={shop.logoUrl}
              file={logo}
              error={logoError}
              onChange={(file, pickError) => {
                setLogo(file)
                setLogoError(pickError)
              }}
            />
            <p className={styles.logoNote}>
              El logo se muestra en todas las ofertas del comercio, también en
              las ya publicadas.
            </p>
          </div>
          <div className={`${styles.group} ${styles.order5}`}>
            <Button type="submit" loading={saving}>
              Guardar cambios
            </Button>
            <Button
              type="button"
              variant="secondary"
              disabled={saving}
              onClick={() => navigate('/admin/shops')}
            >
              Cancelar
            </Button>
          </div>
        </div>

        <div className={styles.side}>
          {shop.latitud !== null && shop.longitud !== null && (
            <div className={styles.order2}>
              <Suspense fallback={null}>
                <LocationMap latitud={shop.latitud} longitud={shop.longitud} />
              </Suspense>
            </div>
          )}
          <section className={`${styles.box} ${styles.order4}`}>
            <h2 className={styles.boxLegend}>Estado del comercio</h2>
            <div>
              <ShopStatusBadge status={shop.estado} />
            </div>
            {shop.estado === 'SUSPENDIDO' ? (
              <Button
                type="button"
                variant="secondary"
                loading={reactivating}
                onClick={reactivate}
              >
                Reactivar comercio
              </Button>
            ) : (
              <Button
                type="button"
                variant="secondary"
                onClick={() => setPendingChange('suspension')}
              >
                Suspender comercio
              </Button>
            )}
            <Button
              type="button"
              variant="secondary"
              onClick={() => setPendingChange('deactivation')}
            >
              Dar de baja
            </Button>
          </section>
        </div>
      </div>

      {pendingChange && (
        <ShopStatusDialog
          change={pendingChange}
          shopName={shop.nombre}
          onConfirm={confirmChange}
          onClose={() => setPendingChange(null)}
        />
      )}
    </form>
  )
}

export default function AdminShopEditPage() {
  const params = useParams()
  const id = Number(params.id)
  const [state, setState] = useState<LoadState | null>(null)

  useEffect(() => {
    let cancelled = false

    getShop(id)
      .then((shop) => {
        if (!cancelled) {
          setState({ id, status: 'ready', shop })
        }
      })
      .catch((error: unknown) => {
        if (!cancelled) {
          setState({ id, status: 'error', message: errorMessage(error) })
        }
      })

    return () => {
      cancelled = true
    }
  }, [id])

  const current = state?.id === id ? state : null

  return (
    <div className={styles.page}>
      <AdminHeader />
      <main className={styles.main} aria-busy={current === null || undefined}>
        {current?.status === 'error' && (
          <div className={styles.form}>
            <Link to="/admin/shops" className={styles.back}>
              ← Volver a Comercios
            </Link>
            <Alert variant="error">{current.message}</Alert>
          </div>
        )}
        {current?.status === 'ready' && current.shop.estado === 'BAJA' && (
          <div className={styles.form}>
            <Link to="/admin/shops" className={styles.back}>
              ← Volver a Comercios
            </Link>
            <Alert variant="error">{DEACTIVATED_MESSAGE}</Alert>
          </div>
        )}
        {current?.status === 'ready' && current.shop.estado !== 'BAJA' && (
          <EditForm key={current.shop.id} initial={current.shop} />
        )}
      </main>
    </div>
  )
}
