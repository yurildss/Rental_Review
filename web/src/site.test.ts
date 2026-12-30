import { readdirSync, readFileSync } from 'node:fs'
import { beforeEach, expect, test, vi } from 'vitest'
import { readTexts } from '../androidTexts'
import { airbnbListingUrl, isValidPassword, toReview, without } from './model'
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
  for (const name of new Set([...used, ...named])) {
    expect(english, name).toHaveProperty(name)
    expect(portuguese, name).toHaveProperty(name)
  }
})

test('texts of the app are read without the Android escapes', async () => {
  expect(JSON.stringify(readTexts('values')) + JSON.stringify(readTexts('values-pt'))).not.toMatch(/&\w+;|\\\\/)
  expect((await inLanguage('pt-BR')).t('app_name')).toBe('Habitold')
  expect((await inLanguage('en-US')).t('no_results', 'abc')).toBe('No results for "abc"')
})

const place = (name: string, iso2 = '') => ({ name, iso2 })
const address = {
  street: 'Rua A', number: '10', city: place('Campinas'), state: place('São Paulo'), country: place('Brazil', 'BR'),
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
  expect(addressText({ street: '', number: '', city: monaco, state: monaco, country: monaco })).toBe('Mônaco')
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
