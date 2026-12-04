import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, Navigate, useSearchParams } from 'react-router'
import logoUrl from '../assets/logo/fyh-horizontal.svg'
import Alert from '../components/Alert.tsx'
import Button from '../components/Button.tsx'
import Checkbox from '../components/Checkbox.tsx'
import PrivacyPolicyDialog from '../components/PrivacyPolicyDialog.tsx'
import SelectField from '../components/SelectField.tsx'
import TextField from '../components/TextField.tsx'
import { useSession } from '../hooks/useSession.ts'
import {
  RETURN_PARAM,
  buildAuthPath,
  getPostLoginPath,
} from '../routes/paths.ts'
import { ApiError } from '../services/apiClient.ts'
import type { FieldErrors } from '../services/apiClient.ts'
import { register } from '../services/authService.ts'
import {
  getCountries,
  getMunicipalities,
} from '../services/geographyService.ts'
import type { Country, Municipality } from '../types/geography.ts'
import styles from './RegisterPage.module.css'

const RATE_LIMIT_WAIT_MS = 60_000
const TOO_MANY_REQUESTS = 429

type SubmitState =
  | { status: 'idle' }
  | { status: 'loading' }
  | { status: 'error'; message: string }
  | { status: 'rateLimited'; message: string }

type FormValues = {
  nombre: string
  correo: string
  contrasena: string
  nacionalidadPais: string
  residenciaPais: string
  residenciaMunicipioId: string
  consentimiento: boolean
}

const EMPTY_FORM: FormValues = {
  nombre: '',
  correo: '',
  contrasena: '',
  nacionalidadPais: '',
  residenciaPais: '',
  residenciaMunicipioId: '',
  consentimiento: false,
}

export default function RegisterPage() {
  const { session: currentSession, setSession } = useSession()
  const [searchParams] = useSearchParams()
  const returnPath = searchParams.get(RETURN_PARAM)
  const [form, setForm] = useState<FormValues>(EMPTY_FORM)
  const [countries, setCountries] = useState<Country[]>([])
  const [municipalities, setMunicipalities] = useState<Municipality[]>([])
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [state, setState] = useState<SubmitState>({ status: 'idle' })
  const [policyOpen, setPolicyOpen] = useState(false)

  useEffect(() => {
    let cancelled = false

    getCountries()
      .then((list) => {
        if (!cancelled) {
          setCountries(list)
        }
      })
      .catch(() => {
        if (!cancelled) {
          setCountries([])
        }
      })

    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    const countryCode = form.residenciaPais
    if (countryCode === '') {
      return
    }

    let cancelled = false

    getMunicipalities(countryCode)
      .then((list) => {
        if (!cancelled) {
          setMunicipalities(list)
        }
      })
      .catch(() => {
        if (!cancelled) {
          setMunicipalities([])
        }
      })

    return () => {
      cancelled = true
    }
  }, [form.residenciaPais])

  useEffect(() => {
    if (state.status !== 'rateLimited') {
      return
    }
    const timer = setTimeout(
      () => setState({ status: 'idle' }),
      RATE_LIMIT_WAIT_MS,
    )
    return () => clearTimeout(timer)
  }, [state.status])

  function update<K extends keyof FormValues>(key: K, value: FormValues[K]) {
    setForm((current) => ({ ...current, [key]: value }))
  }

  function handleCountryChange(value: string) {
    setMunicipalities([])
    setForm((current) => ({
      ...current,
      residenciaPais: value,
      residenciaMunicipioId: '',
    }))
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setFieldErrors({})
    setState({ status: 'loading' })

    try {
      const newSession = await register({
        nombre: form.nombre,
        correo: form.correo,
        contrasena: form.contrasena,
        consentimiento: form.consentimiento,
        nacionalidadPais: form.nacionalidadPais || undefined,
        residenciaPais: form.residenciaPais || undefined,
        residenciaMunicipioId:
          form.residenciaMunicipioId === ''
            ? undefined
            : Number(form.residenciaMunicipioId),
      })
      setSession(newSession)
    } catch (error) {
      if (!(error instanceof ApiError)) {
        setState({
          status: 'error',
          message: 'Error inesperado. Inténtalo de nuevo.',
        })
        return
      }

      if (error.status === TOO_MANY_REQUESTS) {
        setState({ status: 'rateLimited', message: error.message })
        return
      }

      const errors = error.errores
      setFieldErrors(errors)
      setState(
        Object.keys(errors).length > 0
          ? { status: 'idle' }
          : { status: 'error', message: error.message },
      )
    }
  }

  if (currentSession !== null) {
    return (
      <Navigate to={getPostLoginPath(currentSession.rol, returnPath)} replace />
    )
  }

  const loginPath =
    returnPath === null ? '/login' : buildAuthPath('/login', returnPath)
  const loading = state.status === 'loading'
  const rateLimited = state.status === 'rateLimited'
  const countriesReady = countries.length > 0
  const countryChosen = form.residenciaPais !== ''

  return (
    <div className={styles.page}>
      <header className={styles.header}>
        <Link to="/" className={styles.logoLink}>
          <img
            src={logoUrl}
            alt="Feed Your Hunger, logotipo de la web"
            className={styles.logo}
          />
        </Link>
      </header>
      <main className={styles.main}>
        <form className={styles.card} onSubmit={handleSubmit} noValidate>
          <div className={styles.intro}>
            <h1 className={styles.title}>Crea tu cuenta</h1>
          </div>

          {state.status === 'error' && (
            <Alert variant="error">{state.message}</Alert>
          )}
          {state.status === 'rateLimited' && (
            <Alert variant="warning">{state.message}</Alert>
          )}

          <div className={styles.fields}>
            <TextField
              label="Nombre de usuario"
              name="nombre"
              autoComplete="name"
              placeholder="Introduce tu nombre de usuario"
              value={form.nombre}
              error={fieldErrors.nombre}
              onChange={(event) => update('nombre', event.target.value)}
            />
            <TextField
              label="Correo"
              type="email"
              name="correo"
              autoComplete="email"
              placeholder="example@correo.com"
              value={form.correo}
              error={fieldErrors.correo}
              onChange={(event) => update('correo', event.target.value)}
            />
            <TextField
              label="Contraseña"
              type="password"
              name="contrasena"
              autoComplete="new-password"
              placeholder="Introduce tu contraseña"
              hint="Mínimo 10 caracteres. No uses contraseñas comunes."
              value={form.contrasena}
              error={fieldErrors.contrasena}
              onChange={(event) => update('contrasena', event.target.value)}
            />
          </div>

          <div className={styles.fields}>
            <SelectField
              label="Nacionalidad"
              name="nacionalidadPais"
              optional
              disabled={!countriesReady}
              value={form.nacionalidadPais}
              error={fieldErrors.nacionalidadPais}
              onChange={(event) =>
                update('nacionalidadPais', event.target.value)
              }
            >
              <option value="">Selecciona un país</option>
              {countries.map((country) => (
                <option key={country.codigo} value={country.codigo}>
                  {country.nombre}
                </option>
              ))}
            </SelectField>
            <SelectField
              label="País de residencia"
              name="residenciaPais"
              optional
              disabled={!countriesReady}
              value={form.residenciaPais}
              error={fieldErrors.residenciaPais}
              onChange={(event) => handleCountryChange(event.target.value)}
            >
              <option value="">Selecciona un país</option>
              {countries.map((country) => (
                <option key={country.codigo} value={country.codigo}>
                  {country.nombre}
                </option>
              ))}
            </SelectField>
            <SelectField
              label="Municipio"
              name="residenciaMunicipioId"
              optional
              disabled={!countryChosen}
              hint="Si no aparece tu municipio, se guarda solo el país."
              value={form.residenciaMunicipioId}
              error={fieldErrors.residenciaMunicipioId}
              onChange={(event) =>
                update('residenciaMunicipioId', event.target.value)
              }
            >
              <option value="">
                {countryChosen
                  ? 'Selecciona un municipio'
                  : 'Primero elige el país'}
              </option>
              {municipalities.map((municipality) => (
                <option key={municipality.id} value={municipality.id}>
                  {municipality.nombre}
                </option>
              ))}
            </SelectField>
          </div>

          <Checkbox
            name="consentimiento"
            checked={form.consentimiento}
            error={fieldErrors.consentimiento}
            onChange={(event) => update('consentimiento', event.target.checked)}
          >
            Acepto el tratamiento de mis datos personales según la{' '}
            <button
              type="button"
              className={styles.policyLink}
              onClick={() => setPolicyOpen(true)}
            >
              política de privacidad
            </button>
            .
          </Checkbox>

          <Button type="submit" loading={loading} disabled={rateLimited}>
            {loading ? 'Creando cuenta…' : 'Crear cuenta'}
          </Button>

          <p className={styles.login}>
            ¿Ya tienes cuenta? <Link to={loginPath}>Inicia sesión</Link>
          </p>
        </form>
      </main>
      {policyOpen && (
        <PrivacyPolicyDialog onClose={() => setPolicyOpen(false)} />
      )}
    </div>
  )
}
