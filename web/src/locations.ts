import type { City, Country, State } from './model'

/** Same files as the Android app: `scripts/generate_locations.py` describes their format. */
export interface CountryPlaces {
  states: State[]
  cities: Map<string, City[]>
}

export const toRows = (text: string) =>
  text.split('\n').filter((line) => line && !line.startsWith('#')).map((line) => line.split('\t'))

export function toCountryPlaces(countryCode: string, rows: string[][]): CountryPlaces {
  const states: State[] = []
  const cities = new Map<string, City[]>()
  for (const [code, ...rest] of rows) {
    if (code) {
      states.push({ countryCode, name: rest[0], iso2: code })
      cities.set(code, [])
    } else {
      // Cities start with an empty column and come after their state
      cities.get(states[states.length - 1].iso2)!.push({ id: Number(rest[0]), name: rest[1] })
    }
  }
  return { states, cities }
}

// The data has no states for some countries and no cities for hundreds of states. The form needs
// both, so the larger place is offered as the only option.
export const statesOf = ({ name, iso2 }: Country, { states }: CountryPlaces): State[] =>
  states.length ? states : [{ countryCode: iso2, name, iso2 }]

export function citiesOf(state: State, { cities }: CountryPlaces): City[] {
  const found = cities.get(state.iso2) ?? []
  return found.length ? found : [{ id: 0, name: state.name }]
}

async function readRows(name: string) {
  const response = await fetch(`/locations/${name}.txt`)
  if (!response.ok) throw new Error(`${name}: ${response.status}`)
  return toRows(await response.text())
}

const loaded = new Map<string, Promise<unknown>>()
function once<T>(name: string, load: () => Promise<T>): Promise<T> {
  if (!loaded.has(name)) {
    const loading = load()
    loading.catch(() => loaded.delete(name)) // To try again later
    loaded.set(name, loading)
  }
  return loaded.get(name) as Promise<T>
}

export const loadCountries = (): Promise<Country[]> =>
  once('countries', async () => (await readRows('countries')).map(([name, iso2, iso3]) => ({ name, iso2, iso3 })))

export const loadPlaces = (countryCode: string): Promise<CountryPlaces> =>
  once(countryCode, async () => toCountryPlaces(countryCode, await readRows(countryCode)))
