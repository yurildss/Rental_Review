// Fills the local emulators with example accounts and reviews. Never reaches the real project.
const PROJECT = 'demo-rental-review'
const AUTH = 'http://127.0.0.1:9099'
const FIRESTORE = `http://127.0.0.1:8080/v1/projects/${PROJECT}/databases/(default)/documents`
const HEADERS = { 'Content-Type': 'application/json', Authorization: 'Bearer owner' } // Ignores the rules
export const PASSWORD = 'Senha123'

const send = async (url, body, method = 'POST') => {
  const response = await fetch(url, { method, headers: HEADERS, body: body && JSON.stringify(body) })
  if (!response.ok) throw new Error(`${method} ${url}: ${response.status} ${await response.text()}`)
  return response.json()
}

const toValue = (value) => {
  if (value instanceof Date) return { timestampValue: value.toISOString() }
  if (Array.isArray(value)) return { arrayValue: { values: value.map(toValue) } }
  if (typeof value === 'number') return { integerValue: String(value) }
  if (typeof value === 'object') return { mapValue: { fields: toFields(value) } }
  return { stringValue: value }
}
const toFields = (data) => Object.fromEntries(Object.entries(data).map(([name, value]) => [name, toValue(value)]))
export const save = (path, data) => send(`${FIRESTORE}/${path}`, { fields: toFields(data) }, 'PATCH')

export async function clear() {
  await send(`${AUTH}/emulator/v1/projects/${PROJECT}/accounts`, undefined, 'DELETE')
  await send(FIRESTORE.replace('/v1/', '/emulator/v1/'), undefined, 'DELETE')
}

export async function createAccount(name, email) {
  const { localId } = await send(`${AUTH}/identitytoolkit.googleapis.com/v1/accounts:signUp?key=demo`, {
    email, password: PASSWORD, displayName: name,
  })
  await save(`users/${localId}`, { id: localId, name, email })
  return localId
}

/** A drawing, to have photos without a network. */
const photo = (sky, wall, roof, door) =>
  'data:image/svg+xml,' +
  encodeURIComponent(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 800 600" preserveAspectRatio="xMidYMid slice">
<rect width="800" height="600" fill="${sky}"/><circle cx="650" cy="110" r="50" fill="#ffe9a8"/>
<rect y="470" width="800" height="130" fill="#7fb77e"/><rect x="220" y="240" width="360" height="250" fill="${wall}"/>
<path d="M190 250 400 110l210 140z" fill="${roof}"/><rect x="365" y="360" width="80" height="130" fill="${door}"/>
<g fill="#8cc8f5"><rect x="260" y="290" width="70" height="70"/><rect x="480" y="290" width="70" height="70"/></g>
<g fill="#3f9b6b"><circle cx="120" cy="400" r="60"/><circle cx="690" cy="410" r="50"/></g></svg>`)
const PHOTOS = [
  photo('#bfe3fb', '#fff', '#1b5fb4', '#ff702a'),
  photo('#ffc9a3', '#fdf1dc', '#b24a1e', '#1b5fb4'),
  photo('#cfe8d5', '#f08a5d', '#5a1f06', '#fff'),
  photo('#d9d2f0', '#e9eef6', '#4e5c6f', '#b24a1e'),
]

export const PLACES = {
  campinas: { city: { id: 1, name: 'Campinas' }, state: { name: 'São Paulo', iso2: 'SP', countryCode: 'BR' }, country: { name: 'Brazil', iso2: 'BR', iso3: 'BRA' } },
  recife: { city: { id: 2, name: 'Recife' }, state: { name: 'Pernambuco', iso2: 'PE', countryCode: 'BR' }, country: { name: 'Brazil', iso2: 'BR', iso3: 'BRA' } },
  lisbon: { city: { id: 3, name: 'Lisbon' }, state: { name: 'Lisbon', iso2: '11', countryCode: 'PT' }, country: { name: 'Portugal', iso2: 'PT', iso3: 'PRT' } },
}

export const review = (userId, minutesAgo, data) => ({
  title: 'Sem título', rating: 4, review: '', type: 'Apartment', platform: '', listingUrl: '',
  startDate: '2024-02-01', endDate: '2025-06-30', likesIds: [], comments: [], favoriteIdsUsers: [], imageUri: [],
  userId, timestamp: new Date(Date.now() - minutesAgo * 60_000), ...data,
  address: { street: '', number: '', zip: '', countryCode: 'BR', ...PLACES.campinas, ...data.address },
})

/** With the copy that visitors read. */
export async function saveOpen(id, data) {
  const { userId, likesIds, comments, favoriteIdsUsers, ...shown } = data
  await Promise.all([save(`reviews/${id}`, data), save(`publicReviews/${id}`, shown)])
}

export async function seed() {
  await clear()
  const [ana, bia, caio] = [
    await createAccount('Ana Souza', 'ana@example.com'),
    await createAccount('Bia Rocha', 'bia@example.com'),
    await createAccount('Caio Lima', 'caio@example.com'),
  ]
  const comment = (userId, userName, text) => ({ userId, userName, comment: text, timestamp: new Date() })
  const reviews = [
    review(bia, 10, {
      title: 'Apartamento claro perto do parque', imageUri: [PHOTOS[2], PHOTOS[0], PHOTOS[3]], likesIds: [ana, caio],
      review: 'Prédio silencioso e consertos rápidos. O metrô fica a dez minutos a pé.\n\nA água é fraca nos andares altos, principalmente no fim da tarde.',
      address: { street: 'Rua A', number: '10' },
      comments: [comment(caio, 'Caio Lima', 'O condomínio aceita cachorro?'), comment(ana, 'Ana Souza', 'Aceita, até 10 kg.')],
    }),
    review(caio, 60, {
      title: 'Casa de praia para fim de semana', imageUri: [PHOTOS[1]], rating: 5, type: 'House', platform: 'Airbnb',
      listingUrl: 'https://www.airbnb.com/rooms/123', startDate: '2025-01-10', endDate: '2025-01-15',
      review: 'Igual às fotos, com cozinha completa e anfitrião atencioso.', address: PLACES.recife, likesIds: [bia],
    }),
    review(ana, 200, {
      title: 'Quarto pequeno, mas bem localizado', rating: 3, type: 'Room', address: { street: 'Rua do Sol', number: '45', ...PLACES.lisbon },
      review: 'Bom para estudantes. O isolamento acústico deixa a desejar.',
    }),
    ...Array.from({ length: 11 }, (_, index) =>
      review([bia, caio][index % 2], 1000 * (index + 1), {
        title: `Imóvel de exemplo ${index + 1}`, rating: (index % 5) + 1, imageUri: index % 3 ? [PHOTOS[index % 4]] : [],
        type: ['House', 'Apartment', 'Studio', 'Commercial Space'][index % 4], address: { street: 'Avenida Central', number: String(100 + index) },
        review: 'Texto de exemplo para testar a rolagem da página e o tamanho dos cartões.',
      })),
  ]
  // The second one is only for who has an account
  await Promise.all(reviews.map((data, index) => index === 1 ? save(`reviews/example${index + 1}`, data) : saveOpen(`example${index + 1}`, data)))
  return { ana, bia, caio }
}

if (process.argv[1] === import.meta.filename) {
  await seed()
  console.log(`\nExample account: ana@example.com, password ${PASSWORD}\n`)
}
