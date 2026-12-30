import type { Address, Country } from './model'
import { language, t } from './texts'

// Types and places are saved in English whatever the language, and translated only to be shown
const TYPES: Record<string, string> = {
  House: 'type_house',
  Apartment: 'type_apartment',
  Studio: 'type_studio',
  Room: 'type_room',
  'Commercial Space': 'type_commercial',
  Other: 'type_other',
}
export const typeLabel = (type: string) => (TYPES[type] ? t(TYPES[type]) : type)

export function addressText({ street, number, city, state, country }: Address): string {
  const localize = (place: string) => localizedPlace(place, country)
  const parts = [street, number, localize(city.name), localize(state.name), localize(country.name)]
  return [...new Set(parts.filter((part) => part.trim()))].join(', ')
}

/** The country also stands for a state or city that the data does not have. */
export const localizedPlace = (place: string, country?: Pick<Country, 'name' | 'iso2'>) =>
  place === country?.name ? countryName(country.name, country.iso2) : place

export function countryName(name: string, iso2?: string): string {
  if (language !== 'pt' || !iso2) return name
  try {
    return new Intl.DisplayNames('pt-BR', { type: 'region', fallback: 'none' }).of(iso2) ?? name
  } catch {
    return name // Not a country code
  }
}

const dates = new Intl.DateTimeFormat(language === 'pt' ? 'pt-BR' : 'en', { dateStyle: 'medium', timeZone: 'UTC' })

/** Turns the saved "2025-01-10" into "Jan 10, 2025". */
export const periodText = (start: string, end: string) =>
  [start, end]
    .filter(Boolean)
    .map((iso) => (/^\d{4}-\d{2}-\d{2}$/.test(iso) && !isNaN(Date.parse(iso)) ? dates.format(new Date(iso)) : iso))
    .join(' – ')
