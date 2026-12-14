import { useEffect, useState } from 'react'
import { getMunicipalities } from '../services/geographyService.ts'
import type {
  Category,
  CategoryOption,
  ClientOrigin,
  Continent,
  RecipeCountry,
} from '../types/catalog.ts'
import type { Municipality } from '../types/geography.ts'
import { CONTINENT_LABELS, CONTINENT_ORDER } from '../utils/catalogFormat.ts'
import type { FilterState } from '../utils/catalogFilters.ts'
import { RATING_OPTIONS, TIME_OPTIONS } from '../utils/catalogFilters.ts'
import { PRICE_PATTERN } from '../utils/inventoryFormat.ts'
import Checkbox from './Checkbox.tsx'
import SelectField from './SelectField.tsx'
import TextField from './TextField.tsx'
import styles from './CatalogFilters.module.css'

type CatalogFiltersProps = {
  value: FilterState
  onChange: (value: FilterState) => void
  categories: Category[]
  countries: RecipeCountry[]
  origin: ClientOrigin | null
}

type MunicipalityResult = { country: string; items: Municipality[] }

export default function CatalogFilters({
  value,
  onChange,
  categories,
  countries,
  origin,
}: CatalogFiltersProps) {
  const [municipalities, setMunicipalities] =
    useState<MunicipalityResult | null>(null)
  const countryCode = value.pais?.codigo ?? null

  useEffect(() => {
    if (countryCode === null) {
      return
    }
    let cancelled = false
    getMunicipalities(countryCode)
      .then((items) => {
        if (!cancelled) setMunicipalities({ country: countryCode, items })
      })
      .catch(() => {
        if (!cancelled) setMunicipalities({ country: countryCode, items: [] })
      })
    return () => {
      cancelled = true
    }
  }, [countryCode])

  const municipalityItems =
    municipalities !== null && municipalities.country === countryCode
      ? municipalities.items
      : []

  const continents = CONTINENT_ORDER.filter((continent) =>
    countries.some((country) => country.continente === continent),
  )
  const visibleCountries =
    value.continente === null
      ? countries
      : countries.filter((country) => country.continente === value.continente)

  function isChecked(option: CategoryOption) {
    return value.opciones.some((item) => item.id === option.id)
  }

  function toggleOption(option: CategoryOption, checked: boolean) {
    onChange({
      ...value,
      opciones: checked
        ? [...value.opciones, option]
        : value.opciones.filter((item) => item.id !== option.id),
    })
  }

  function changeContinent(code: string) {
    const continente = code === '' ? null : (code as Continent)
    const keepCountry =
      continente === null || value.pais === null
        ? value.pais
        : countries.find(
              (country) =>
                country.codigo === value.pais?.codigo &&
                country.continente === continente,
            )
          ? value.pais
          : null
    onChange({
      ...value,
      continente,
      pais: keepCountry,
      municipio: keepCountry === null ? null : value.municipio,
    })
  }

  function changeCountry(code: string) {
    const country = countries.find((item) => item.codigo === code) ?? null
    onChange({
      ...value,
      pais:
        country === null
          ? null
          : { codigo: country.codigo, nombre: country.nombre },
      municipio: null,
    })
  }

  function changeMunicipality(id: string) {
    const municipality =
      municipalityItems.find((item) => String(item.id) === id) ?? null
    onChange({ ...value, municipio: municipality })
  }

  function changePrice(field: 'precioMin' | 'precioMax', text: string) {
    if (PRICE_PATTERN.test(text)) {
      onChange({ ...value, [field]: text })
    }
  }

  return (
    <div className={styles.filters}>
      {categories.length > 0 && (
        <section className={styles.group}>
          <h3 className={styles.groupTitle}>Categorías</h3>
          {categories.map((category) => (
            <fieldset key={category.id} className={styles.fieldset}>
              <legend className={styles.legend}>{category.nombre}</legend>
              {category.opciones.map((option) => (
                <Checkbox
                  key={option.id}
                  checked={isChecked(option)}
                  onChange={(event) =>
                    toggleOption(option, event.target.checked)
                  }
                >
                  {option.nombre}
                </Checkbox>
              ))}
            </fieldset>
          ))}
        </section>
      )}

      <section className={styles.group}>
        <h3 className={styles.groupTitle}>Origen</h3>
        {origin?.residencia && (
          <Checkbox
            checked={value.miResidencia}
            onChange={(event) =>
              onChange({ ...value, miResidencia: event.target.checked })
            }
          >
            Mi residencia
          </Checkbox>
        )}
        {origin?.nacionalidad && (
          <Checkbox
            checked={value.miNacionalidad}
            onChange={(event) =>
              onChange({ ...value, miNacionalidad: event.target.checked })
            }
          >
            Mi nacionalidad
          </Checkbox>
        )}
        <SelectField
          label="Continente"
          value={value.continente ?? ''}
          onChange={(event) => changeContinent(event.target.value)}
          disabled={continents.length === 0}
        >
          <option value="">Selecciona un continente</option>
          {continents.map((continent) => (
            <option key={continent} value={continent}>
              {CONTINENT_LABELS[continent]}
            </option>
          ))}
        </SelectField>
        <SelectField
          label="País"
          value={value.pais?.codigo ?? ''}
          onChange={(event) => changeCountry(event.target.value)}
          disabled={visibleCountries.length === 0}
        >
          <option value="">Selecciona un país</option>
          {visibleCountries.map((country) => (
            <option key={country.codigo} value={country.codigo}>
              {country.nombre}
            </option>
          ))}
        </SelectField>
        <SelectField
          label="Municipio"
          value={value.municipio === null ? '' : String(value.municipio.id)}
          onChange={(event) => changeMunicipality(event.target.value)}
          disabled={value.pais === null}
        >
          <option value="">
            {value.pais === null
              ? 'Elige primero un país'
              : 'Selecciona un municipio'}
          </option>
          {municipalityItems.map((municipality) => (
            <option key={municipality.id} value={municipality.id}>
              {municipality.nombre}
            </option>
          ))}
        </SelectField>
      </section>

      <section className={styles.group}>
        <h3 className={styles.groupTitle}>Valoración, precio y tiempo</h3>
        <SelectField
          label="Valoración mínima"
          value={value.valoracionMin ?? ''}
          onChange={(event) =>
            onChange({
              ...value,
              valoracionMin:
                event.target.value === '' ? null : Number(event.target.value),
            })
          }
        >
          <option value="">Cualquiera</option>
          {RATING_OPTIONS.map((rating) => (
            <option key={rating} value={rating}>
              {rating} o más
            </option>
          ))}
        </SelectField>
        <div className={styles.priceRow}>
          <TextField
            label="Precio mínimo (€)"
            inputMode="decimal"
            placeholder="0"
            value={value.precioMin}
            onChange={(event) => changePrice('precioMin', event.target.value)}
          />
          <TextField
            label="Precio máximo (€)"
            inputMode="decimal"
            placeholder="Sin límite"
            value={value.precioMax}
            onChange={(event) => changePrice('precioMax', event.target.value)}
          />
        </div>
        <SelectField
          label="Tiempo máximo de preparación"
          value={value.tiempoMax ?? ''}
          onChange={(event) =>
            onChange({
              ...value,
              tiempoMax:
                event.target.value === '' ? null : Number(event.target.value),
            })
          }
        >
          <option value="">Sin límite</option>
          {TIME_OPTIONS.map((minutes) => (
            <option key={minutes} value={minutes}>
              {minutes} min
            </option>
          ))}
        </SelectField>
      </section>
    </div>
  )
}
