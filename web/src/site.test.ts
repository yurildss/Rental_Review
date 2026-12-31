import { readdirSync, readFileSync } from 'node:fs'
import { beforeEach, expect, test, vi } from 'vitest'
import { readTexts } from '../androidTexts'
import { findOptions } from './Combobox'
import { emptyForm, errorsOf, toContent, toForm } from './form'
import { applyChange } from './lists'
import { citiesOf, statesOf, toCountryPlaces, toRows } from './locations'
import { REASONS } from './moderation'
import { airbnbListingUrl, isValidPassword, toReview, without } from './model'
import { sendToCloudinary } from './photos'
import { siteTexts } from './siteTexts'

async function inLanguage(language: string) {
  vi.resetModules()
  vi.stubGlobal('localStorage', { getItem: () => null })
  vi.stubGlobal('navigator', { language })
  vi.stubGlobal('document', { documentElement: {} })
  return { ...(await import('./texts')), ...(await import('./labels')) }
}
beforeEach(() => void vi.unstubAllGlobals())

test('every text used in the site exists in both languages', () => {
  const source = readdirSync('src').filter((file) => /^(?!.*test).*\.tsx?$/.test(file))
    .map((file) => readFileSync(`src/${file}`, 'utf8')).join('\n')
  const used = [...source.matchAll(/\bt\('(\w+)'/g)].map((match) => match[1])
  const named = [...source.matchAll(/'(\w+_error|site_\w+|type_\w+)'|(?:title|hint|action|label)="(\w+)"/g)]
    .map((match) => match[1] ?? match[2])
  expect(used.length).toBeGreaterThan(30)
  const english = { ...readTexts('values'), ...siteTexts.en }
  // The Android app does not repeat the name of the app in Portuguese
  const portuguese = { app_name: '', ...readTexts('values-pt'), ...siteTexts.pt }
  for (const name of new Set([...used, ...named, ...Object.values(REASONS)])) {
    expect(english, name).toHaveProperty(name)
    expect(portuguese, name).toHaveProperty(name)
  }
})

test('texts of the app are read without the Android escapes', async () => {
  expect(JSON.stringify(readTexts('values')) + JSON.stringify(readTexts('values-pt'))).not.toMatch(/&\w+;|\\\\/)
  expect((await inLanguage('pt-BR')).t('app_name')).toBe('Habitold')
  expect((await inLanguage('en-US')).t('no_results', 'abc')).toBe('No results for "abc"')
})

const place = (name: string, iso2 = '') => ({ id: 1, countryCode: iso2, name, iso2, iso3: '' })
const address = {
  street: 'Rua A', number: '10', zip: '', countryCode: 'BR', city: place('Campinas'), state: place('São Paulo'), country: place('Brazil', 'BR'),
}

test('types, places and dates follow the language', async () => {
  const pt = await inLanguage('pt-BR')
  expect(pt.typeLabel('House')).toBe('Casa')
  expect(pt.typeLabel('Castle')).toBe('Castle')
  expect(pt.addressText(address)).toBe('Rua A, 10, Campinas, São Paulo, Brasil')
  expect(pt.periodText('2025-01-10', '2025-01-15')).toBe('10 de jan. de 2025 – 15 de jan. de 2025')
  const en = await inLanguage('de')
  expect(en.addressText(address)).toBe('Rua A, 10, Campinas, São Paulo, Brazil')
  expect(en.periodText('2025-01-10', '')).toBe('Jan 10, 2025')
  expect(en.periodText('last year', '2025-99-99')).toBe('last year – 2025-99-99')
})

test('places without states or cities are not repeated', async () => {
  const monaco = place('Monaco', 'MC')
  const { addressText } = await inLanguage('pt-BR')
  expect(addressText({ ...address, street: '', number: '', city: monaco, state: monaco, country: monaco })).toBe('Mônaco')
})

test('old and damaged reviews can be read', () => {
  expect(toReview('1', { imageUri: 'http://photo' }).photos).toEqual(['https://photo'])
  const damaged = toReview('2', { imageUri: [1, '', 'https://a'], comments: [null, { comment: 'Hi' }], address: 'x', rating: 'x' })
  expect(damaged.photos).toEqual(['https://a'])
  expect(damaged.comments[1]).toEqual({ userId: '', comment: 'Hi', userName: '' })
  expect(damaged.rating).toBe(0)
})

test('nothing from blocked people is left', () => {
  const comments = [{ userId: 'bad', comment: 'x' }, { userId: 'good', comment: 'y' }]
  const reviews = [toReview('1', { userId: 'bad' }), toReview('2', { userId: 'good', comments })]
  const left = without(reviews, new Set(['bad']))
  expect(left.map(({ id }) => id)).toEqual(['2'])
  expect(left[0].comments.map(({ comment }) => comment)).toEqual(['y'])
})

test('only links of Airbnb listings are opened', () => {
  expect(airbnbListingUrl('airbnb.com.br/rooms/123?guests=2')).toBe('https://www.airbnb.com/rooms/123')
  expect(airbnbListingUrl('https://abnb.me/abc')).toBe('https://abnb.me/abc')
  for (const text of ['javascript:alert(1)', 'https://airbnb.com.evil.com/rooms/1', 'https://evil.com/airbnb.com/rooms/1', '']) {
    expect(airbnbListingUrl(text)).toBeNull()
  }
})

test('passwords follow the rules of the app', () => {
  expect(isValidPassword('Senha123')).toBe(true)
  for (const text of ['Ab1', 'senha123', 'SENHA123', 'SenhaSenha', 'Senha 123']) expect(isValidPassword(text)).toBe(false)
})

const brazil = { name: 'Brazil', iso2: 'BR', iso3: 'BRA' }
const filled = {
  ...emptyForm, title: ' Boa casa ', type: 'House', startDate: '2024-01-01', endDate: '2024-02-01', street: 'Rua A', number: '10',
  country: brazil, state: { countryCode: 'BR', name: 'São Paulo', iso2: 'SP' }, city: { id: 7, name: 'Campinas' },
}

test('the form asks for the same fields as the app', () => {
  expect(Object.keys(errorsOf(emptyForm)).sort()).toEqual(['city', 'country', 'endDate', 'startDate', 'state', 'title', 'type'])
  expect(errorsOf(filled)).toEqual({})
  expect(errorsOf({ ...filled, title: '  ' })).toEqual({ title: 'title_required' })
  expect(errorsOf({ ...filled, endDate: '2023-12-31' })).toEqual({ endDate: 'site_dates_order' })
  expect(errorsOf({ ...filled, listingUrl: 'nothing' })).toEqual({}) // Not asked in a regular rental
  expect(errorsOf({ ...filled, platform: 'Airbnb', listingUrl: 'nothing' })).toEqual({ listingUrl: 'listing_invalid' })
})

test('the address of an Airbnb host is never saved', () => {
  const listingUrl = 'airbnb.com.br/rooms/123?guests=2'
  const stay = toContent({ ...filled, platform: 'Airbnb', listingUrl }, [])
  expect(stay.address).toMatchObject({ street: '', number: '', countryCode: 'BR', city: { id: 7, name: 'Campinas' } })
  expect(stay.listingUrl).toBe('https://www.airbnb.com/rooms/123')
  const rental = toContent({ ...filled, listingUrl }, ['https://photo'])
  expect(rental).toMatchObject({ title: 'Boa casa', listingUrl: '', photos: ['https://photo'], address: { street: 'Rua A' } })
  expect(toContent(toForm(toReview('1', { ...rental, imageUri: rental.photos }), true), rental.photos)).toEqual(rental)
})

test('places without states or cities offer the larger place', () => {
  const file = readFileSync('../app/src/main/assets/locations/BR.txt', 'utf8')
  const places = toCountryPlaces('BR', toRows(file))
  const state = statesOf(brazil, places).find(({ iso2 }) => iso2 === 'SP')!
  expect(citiesOf(state, places).map(({ name }) => name)).toContain('Campinas')
  const none = toCountryPlaces('AQ', toRows('# Only the credit\n'))
  const antarctica = { name: 'Antarctica', iso2: 'AQ', iso3: 'ATA' }
  expect(statesOf(antarctica, none)).toEqual([{ countryCode: 'AQ', name: 'Antarctica', iso2: 'AQ' }])
  expect(citiesOf(statesOf(antarctica, none)[0], none)).toEqual([{ id: 0, name: 'Antarctica' }])
})

test('every location file can be read', () => {
  const folder = '../app/src/main/assets/locations'
  const countries = toRows(readFileSync(`${folder}/countries.txt`, 'utf8'))
  expect(countries.length).toBeGreaterThan(200)
  for (const [, code] of countries) {
    const { states, cities } = toCountryPlaces(code, toRows(readFileSync(`${folder}/${code}.txt`, 'utf8')))
    expect(cities.size, code).toBe(states.length)
    for (const city of [...cities.values()].flat()) expect(city.id > 0 && city.name, code).toBeTruthy()
  }
})

test('options are found without accents, best ones first', () => {
  const names = ['Mogi São João', 'São Paulo', 'Santos', 'Sao Joaquim']
  expect(findOptions(names, 'sao').map((index) => names[index])).toEqual(['São Paulo', 'Sao Joaquim', 'Mogi São João'])
  expect(findOptions(names, 'x')).toEqual([])
  expect(findOptions(names, '')).toHaveLength(4)
})

test('a change reaches only its review, and a deleted one leaves', () => {
  const reviews = ['1', '2', '3'].map((id) => toReview(id, {}))
  expect(applyChange(reviews, (review) => (review.id === '2' ? null : review)).map(({ id }) => id)).toEqual(['1', '3'])
  expect(applyChange(reviews, (review) => ({ ...review, title: review.id })).map(({ title }) => title)).toEqual(['1', '2', '3'])
})

test('photos go to Cloudinary, and a refused one is an error', async () => {
  const send = vi.fn(async (_url: string, _request: RequestInit) => Response.json({ secure_url: 'https://res/1.jpg' }))
  vi.stubGlobal('fetch', send)
  expect(await sendToCloudinary(new Blob(['x']))).toBe('https://res/1.jpg')
  const [url, request] = send.mock.calls[0]
  expect(url).toBe('https://api.cloudinary.com/v1_1/dgfwjjbx8/image/upload')
  expect((request.body as FormData).get('upload_preset')).toBe('reviewsImages')
  send.mockResolvedValue(Response.json({ error: {} }, { status: 400 }))
  await expect(sendToCloudinary(new Blob(['x']))).rejects.toThrow('400')
})

test('the reasons of a report are the ones of the app', () => {
  const kotlin = readFileSync('../app/src/main/java/com/example/rentalreview/screen/moderation/Moderation.kt', 'utf8')
  const inApp = [...kotlin.matchAll(/"([^"]+)" to R\.string\.(reason_\w+)/g)].map(([, reason, text]) => [reason, text])
  expect(Object.entries(REASONS)).toEqual(inApp)
})
