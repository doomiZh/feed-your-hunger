import { lazy, Suspense, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import AdminHeader from '../components/AdminHeader.tsx'
import Alert from '../components/Alert.tsx'
import Button from '../components/Button.tsx'
import Checkbox from '../components/Checkbox.tsx'
import LogoPicker from '../components/LogoPicker.tsx'
import TextField from '../components/TextField.tsx'
import { ApiError } from '../services/apiClient.ts'
import type { FieldErrors } from '../services/apiClient.ts'
import {
  createShop,
  uploadShopLogo,
  verifyAddress,
} from '../services/shopService.ts'
import type { Coordinates, CreatedShop } from '../types/shop.ts'
import styles from './AdminShopFormPage.module.css'

const LocationMap = lazy(() => import('../components/LocationMap.tsx'))

const UNEXPECTED_ERROR = 'Error inesperado. Inténtalo de nuevo.'

type FormValues = {
  correo: string
  nombre: string
  direccion: string
}

type Created = {
  shop: CreatedShop
  logoError: string | null
}

function errorMessage(error: unknown): string {
  return error instanceof ApiError ? error.message : UNEXPECTED_ERROR
}

function Credentials({ created }: { created: Created }) {
  const navigate = useNavigate()
  const { shop, logoError } = created

  function copy() {
    void navigator.clipboard.writeText(
      `${shop.correo}\n${shop.contrasenaGenerada}`,
    )
  }

  return (
    <div className={styles.credentials}>
      <h1 className={styles.title}>Comercio creado</h1>
      <Alert variant="success">
        Se ha creado la cuenta de «{shop.nombre}».
      </Alert>
      {logoError && <Alert variant="error">{logoError}</Alert>}
      <section className={styles.box}>
        <h2 className={styles.boxTitle}>Credenciales de acceso</h2>
        <TextField label="Correo" value={shop.correo} disabled readOnly />
        <TextField
          label="Contraseña generada"
          value={shop.contrasenaGenerada}
          disabled
          readOnly
        />
        <Button type="button" variant="secondary" onClick={copy}>
          Copiar credenciales
        </Button>
      </section>
      <Alert variant="warning">
        Se muestran una sola vez. Anótalas y entrégalas al comercio fuera del
        sistema: después no se podrán volver a ver.
      </Alert>
      <Button
        type="button"
        onClick={() => navigate('/admin/shops', { replace: true })}
      >
        He anotado las credenciales
      </Button>
    </div>
  )
}

export default function AdminShopCreatePage() {
  const [form, setForm] = useState<FormValues>({
    correo: '',
    nombre: '',
    direccion: '',
  })
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [location, setLocation] = useState<Coordinates | null>(null)
  const [verifying, setVerifying] = useState(false)
  const [verifyError, setVerifyError] = useState<string | null>(null)
  const [exists, setExists] = useState(false)
  const [notRegistered, setNotRegistered] = useState(false)
  const [logo, setLogo] = useState<File | null>(null)
  const [logoError, setLogoError] = useState<string | undefined>()
  const [submitting, setSubmitting] = useState(false)
  const [submitError, setSubmitError] = useState<string | null>(null)
  const [created, setCreated] = useState<Created | null>(null)

  const ready = location !== null && exists && notRegistered

  function update(key: keyof FormValues, value: string) {
    setForm((current) => ({ ...current, [key]: value }))
    if (key === 'direccion') {
      setLocation(null)
      setVerifyError(null)
    }
  }

  async function handleVerify() {
    setVerifying(true)
    setVerifyError(null)
    setFieldErrors((current) => {
      const next = { ...current }
      delete next.direccion
      return next
    })
    try {
      setLocation(await verifyAddress(form.direccion))
    } catch (error) {
      setLocation(null)
      if (error instanceof ApiError && error.errores.direccion) {
        setFieldErrors((current) => ({
          ...current,
          direccion: error.errores.direccion,
        }))
      } else {
        setVerifyError(errorMessage(error))
      }
    } finally {
      setVerifying(false)
    }
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!ready) {
      return
    }
    setSubmitting(true)
    setSubmitError(null)
    setFieldErrors({})

    let shop: CreatedShop
    try {
      shop = await createShop(form)
    } catch (error) {
      if (error instanceof ApiError && Object.keys(error.errores).length > 0) {
        setFieldErrors(error.errores)
        if (error.errores.direccion) {
          setLocation(null)
        }
      } else {
        setSubmitError(errorMessage(error))
      }
      setSubmitting(false)
      return
    }

    let uploadError: string | null = null
    if (logo !== null) {
      try {
        await uploadShopLogo(shop.id, logo)
      } catch (error) {
        uploadError =
          error instanceof ApiError && error.errores.logo
            ? error.errores.logo
            : errorMessage(error)
      }
    }
    setCreated({ shop, logoError: uploadError })
  }

  return (
    <div className={styles.page}>
      <AdminHeader />
      <main className={styles.main}>
        {created ? (
          <Credentials created={created} />
        ) : (
          <form className={styles.form} onSubmit={handleSubmit} noValidate>
            <Link to="/admin/shops" className={styles.back}>
              ← Volver a Comercios
            </Link>
            <h1 className={styles.title}>Nuevo comercio</h1>
            {submitError && <Alert variant="error">{submitError}</Alert>}

            <div className={styles.columns}>
              <div className={styles.column}>
                <div className={`${styles.group} ${styles.order1}`}>
                  <TextField
                    label="Correo de la cuenta"
                    type="email"
                    name="correo"
                    autoComplete="off"
                    placeholder="correo@comercio.es"
                    hint="La cuenta se crea con una contraseña generada."
                    value={form.correo}
                    error={fieldErrors.correo}
                    onChange={(event) => update('correo', event.target.value)}
                  />
                  <TextField
                    label="Nombre del comercio"
                    name="nombre"
                    autoComplete="off"
                    placeholder="Nombre visible en el mapa"
                    value={form.nombre}
                    error={fieldErrors.nombre}
                    onChange={(event) => update('nombre', event.target.value)}
                  />
                  <TextField
                    label="Dirección"
                    name="direccion"
                    autoComplete="off"
                    placeholder="Calle, número y municipio"
                    value={form.direccion}
                    error={fieldErrors.direccion}
                    onChange={(event) =>
                      update('direccion', event.target.value)
                    }
                  />
                  <Button
                    type="button"
                    variant="secondary"
                    loading={verifying}
                    disabled={form.direccion.trim() === ''}
                    onClick={handleVerify}
                  >
                    <span className={styles.longLabel}>
                      Comprobar dirección en el mapa
                    </span>
                    <span className={styles.shortLabel}>
                      Comprobar dirección
                    </span>
                  </Button>
                  {verifyError && <Alert variant="error">{verifyError}</Alert>}
                </div>
                <div className={styles.order3}>
                  <LogoPicker
                    currentUrl={null}
                    file={logo}
                    error={logoError}
                    onChange={(file, error) => {
                      setLogo(file)
                      setLogoError(error)
                    }}
                  />
                </div>
              </div>

              <div className={styles.side}>
                {location && (
                  <div className={`${styles.group} ${styles.order2}`}>
                    <Alert variant="success">
                      Dirección ubicada. Comprueba que el punto del mapa es el
                      local.
                    </Alert>
                    <Suspense fallback={null}>
                      <LocationMap
                        latitud={location.latitud}
                        longitud={location.longitud}
                      />
                    </Suspense>
                  </div>
                )}
                <fieldset className={`${styles.box} ${styles.order4}`}>
                  <legend className={styles.boxLegend}>
                    Antes de crear la cuenta, verifica:
                  </legend>
                  <Checkbox
                    checked={exists}
                    onChange={(event) => setExists(event.target.checked)}
                  >
                    El comercio existe físicamente
                  </Checkbox>
                  <Checkbox checked={location !== null} disabled readOnly>
                    La dirección es ubicable (se marca al comprobarla)
                  </Checkbox>
                  <Checkbox
                    checked={notRegistered}
                    onChange={(event) => setNotRegistered(event.target.checked)}
                  >
                    El local no está ya registrado
                  </Checkbox>
                </fieldset>
                <div className={`${styles.group} ${styles.order5}`}>
                  <Button
                    type="submit"
                    loading={submitting}
                    disabled={!ready}
                    aria-describedby={ready ? undefined : 'create-note'}
                  >
                    Crear comercio y generar credenciales
                  </Button>
                  {!ready && (
                    <p className={styles.note} id="create-note">
                      Se activa cuando la dirección está ubicada y los tres
                      criterios están marcados.
                    </p>
                  )}
                </div>
              </div>
            </div>
          </form>
        )}
      </main>
    </div>
  )
}
