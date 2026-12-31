import { useEffect, useMemo, useState } from 'react'
import { Combobox } from './Combobox'
import type { FormErrors, Location } from './form'
import { localizedPlace } from './labels'
import { citiesOf, loadCountries, loadPlaces, statesOf, type CountryPlaces } from './locations'
import { errorText, showMessage } from './messages'
import type { Country } from './model'
import { language, t } from './texts'

interface LocationFieldsProps {
  value: Location
  onChange: (value: Location) => void
  errors?: FormErrors
}

/** Country, state and city. Each one is only offered after the larger place is chosen. */
export function LocationFields({ value: { country, state, city }, onChange, errors = {} }: LocationFieldsProps) {
  const [countries, setCountries] = useState<Country[]>()
  const [places, setPlaces] = useState<CountryPlaces & { of: string }>()
  const code = country?.iso2

  useEffect(() => {
    loadCountries().then(
      (found) =>
        setCountries(found.toSorted((a, b) => localizedPlace(a.name, a).localeCompare(localizedPlace(b.name, b), language))),
      (error) => showMessage(t(errorText(error))),
    )
  }, [])
  useEffect(() => {
    let current = true
    if (code) {
      loadPlaces(code).then(
        (found) => current && setPlaces({ ...found, of: code }),
        (error) => current && showMessage(t(errorText(error))),
      )
    }
    return () => void (current = false)
  }, [code])

  const ready = places && places.of === code ? places : undefined
  const states = useMemo(() => country && ready && statesOf(country, ready), [country, ready])
  const cities = useMemo(() => state && ready && citiesOf(state, ready), [state, ready])
  const nameIn = (place: { name: string }) => localizedPlace(place.name, country)

  return (
    <>
      <Combobox
        label={t('country')}
        options={countries?.map((option) => localizedPlace(option.name, option))}
        value={country ? nameIn(country) : ''}
        onChange={(index) => {
          if (countries![index].iso2 !== code) onChange({ country: countries![index] })
        }}
        error={errors.country}
      />
      <Combobox
        label={t('state')}
        options={states?.map(nameIn)}
        value={state ? nameIn(state) : ''}
        onChange={(index) => {
          if (states![index].iso2 !== state?.iso2) onChange({ country, state: states![index] })
        }}
        error={errors.state}
      />
      <Combobox
        label={t('city')}
        options={cities?.map(nameIn)}
        value={city ? nameIn(city) : ''}
        onChange={(index) => onChange({ country, state, city: cities![index] })}
        error={errors.city}
      />
    </>
  )
}
