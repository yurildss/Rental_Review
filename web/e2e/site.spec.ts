import { expect, test, type Page } from '@playwright/test'
import { createAccount, PASSWORD, PLACES, review, save, seed } from '../demo/seed.mjs'

let ids: { ana: string; bia: string; caio: string }
test.beforeEach(async () => void (ids = await seed()))

async function logIn(page: Page, email = 'ana@example.com', password = PASSWORD) {
  await page.getByLabel('E-mail').fill(email)
  await page.getByLabel('Senha', { exact: true }).fill(password)
  await page.getByRole('button', { name: 'Entrar' }).click()
}
const feedTitle = (page: Page) => page.getByRole('heading', { name: 'Avaliações recentes' })

test('creates an account that the app also understands', async ({ page }) => {
  await page.goto('/')
  await page.getByRole('link', { name: 'Criar conta grátis' }).click()
  const send = page.getByRole('button', { name: 'Criar conta' })
  const error = page.getByRole('alert')
  await send.click()
  await expect(error).toHaveText('Informe o seu nome')
  await page.getByLabel('Nome').fill('Duda Reis')
  await page.getByLabel('E-mail').fill('duda@example')
  await send.click()
  await expect(error).toHaveText('Informe um e-mail válido.')
  await page.getByLabel('E-mail').fill('duda@example.com')
  await page.getByLabel('Senha', { exact: true }).fill(PASSWORD)
  await page.getByLabel('Repita a senha').fill(PASSWORD)
  await send.click()
  await expect(error).toHaveText(/Aceite os termos/)
  await page.getByRole('checkbox').check()
  await send.click()
  await expect(feedTitle(page)).toBeVisible()
  await expect(page.getByRole('status').filter({ hasText: 'Conta criada!' })).toBeVisible()

  const answer = await fetch(
    'http://127.0.0.1:8080/v1/projects/demo-rental-review/databases/(default)/documents/users',
    { headers: { Authorization: 'Bearer owner' } },
  )
  const users = (await answer.json()).documents.map((user: { fields: object }) => user.fields)
  expect(users).toContainEqual({
    id: { stringValue: expect.any(String) },
    name: { stringValue: 'Duda Reis' },
    email: { stringValue: 'duda@example.com' },
  })
})

test('visitors search for a city and see it after the login', async ({ page }) => {
  await page.goto('/')
  await page.getByRole('button', { name: 'Ver avaliações' }).click()
  await expect(page.getByRole('alert')).toHaveText('Escolha o país, o estado e a cidade.')
  await expect(page.getByLabel('País')).toHaveValue('Brasil')
  await page.getByLabel('Estado').fill('sao paulo')
  await page.getByRole('option', { name: 'São Paulo' }).click()
  await page.getByLabel('Cidade').fill('campinas')
  await page.getByRole('option', { name: 'Campinas', exact: true }).click()
  await page.getByRole('button', { name: 'Ver avaliações' }).click()
  await expect(page.getByRole('heading', { name: 'Avaliações em Campinas' })).toBeVisible()
  await expect(page.locator('article h2').first()).toHaveText('Apartamento claro perto do parque')
  // Only for who has an account
  await page.goto('/search?country=BR&state=PE&city=Recife')
  await expect(page.getByRole('heading', { name: /^Nenhuma avaliação em Recife/ })).toBeVisible()
  await page.locator('main').getByRole('link', { name: 'Entrar' }).click()
  await logIn(page)
  await expect(page.getByText('Casa de praia para fim de semana')).toBeVisible()
})

test('visitors read an open review, without the people in it', async ({ page }) => {
  const answers: Promise<string>[] = []
  page.on('response', (answer) => void (answer.url().includes(':8080') && answers.push(answer.text().catch(() => ''))))
  await page.goto('/')
  await expect(page.locator('article')).toHaveCount(6)
  await expect(page.getByText('Casa de praia para fim de semana')).toHaveCount(0)
  await expect(page.getByRole('button', { name: /^(Curtir|Salvar)/ })).toHaveCount(0)
  await page.getByRole('link', { name: 'Apartamento claro perto do parque' }).click()
  await expect(page.getByRole('heading', { level: 1, name: 'Apartamento claro perto do parque' })).toBeVisible()
  await expect(page.getByText('Rua A, 10, Campinas, São Paulo, Brasil')).toBeVisible()
  await expect(page.getByRole('link', { name: 'Denunciar avaliação' })).toHaveAttribute('href', /^mailto:.*example1$/)
  await expect(page.getByText('cachorro')).toHaveCount(0)
  const received = (await Promise.all(answers)).join()
  expect(received).toContain('Apartamento claro')
  for (const secret of [ids.ana, ids.bia, ids.caio, 'Caio Lima', 'cachorro']) expect(received).not.toContain(secret)

  await page.locator('main').getByRole('link', { name: 'Entrar' }).click()
  await logIn(page)
  await expect(page.getByText('O condomínio aceita cachorro?')).toBeVisible()
  await page.getByLabel('Perfil').click()
  await page.getByRole('button', { name: 'Sair' }).click()
  await expect(page.getByRole('heading', { name: 'Perguntas e comentários' })).toBeVisible()
  await expect(page.getByText('O condomínio aceita cachorro?')).toHaveCount(0)
})

test('the author closes a review to visitors and opens it again', async ({ page }) => {
  await open(page, '/my-reviews')
  const visitors = page.getByRole('switch', { name: 'Mostrar também para quem não tem conta' })
  for (const isOpen of [false, true]) {
    await page.goto('/review/example3/edit')
    await expect(visitors).toBeChecked({ checked: !isOpen })
    await visitors.click()
    await page.getByRole('button', { name: 'Salvar alterações' }).click()
    await expect(page.getByRole('heading', { level: 1, name: 'Quarto pequeno, mas bem localizado' })).toBeVisible()
    expect(await saved('publicReviews/example3')).toEqual(isOpen ? shownIn(await saved('reviews/example3')) : null)
  }
})

test('shares a review by its link, which has a preview', async ({ page, browser, request }) => {
  // Instead of the clipboard, which each browser protects in its own way
  await page.addInitScript(() => {
    const copied: string[] = []
    Object.assign(window, { copied })
    Object.defineProperty(navigator, 'clipboard', { value: { writeText: async (text: string) => void copied.push(text) } })
  })
  const copied = () => page.evaluate(() => (window as unknown as { copied: string[] }).copied.at(-1)!)
  const share = page.getByRole('button', { name: /^Compartilhar/ })
  const message = page.getByRole('status').filter({ hasText: 'Link copiado.' })
  await page.goto('/review/example1')
  const title = await page.getByRole('heading', { level: 1 }).innerText()
  await share.click()
  await expect(message).toHaveText('Link copiado.')
  const link = await copied()

  const html = await (await request.get(link)).text()
  expect(html).toContain('og:title" content="Quem morou conta')
  expect(html).toContain('og:image" content="https://habitold.zuhub.com.br/share.jpg')
  expect((await request.get('/share.jpg')).headers()['content-type']).toBe('image/jpeg')

  const friend = await browser.newPage()
  await friend.goto(link)
  await expect(friend.getByRole('heading', { level: 1, name: title })).toBeVisible()
  await friend.close()

  // The author hears that this one is not for everybody
  await page.goto('/login')
  await logIn(page)
  await expect(feedTitle(page)).toBeVisible()
  await page.goto('/review/example2')
  await share.click()
  await expect(message).toHaveText('Link copiado. Só quem tem conta consegue abrir esta avaliação.')
})

test('on a phone, sharing opens the options of the phone', async ({ page }) => {
  await page.addInitScript(() => {
    const original = window.matchMedia.bind(window)
    window.matchMedia = (query) => (query === '(pointer: coarse)' ? ({ matches: true } as MediaQueryList) : original(query))
    Object.defineProperty(navigator, 'share', { value: async (data: object) => void Object.assign(window, { shared: data }) })
  })
  await page.goto('/review/example1')
  const title = await page.getByRole('heading', { level: 1 }).innerText()
  await page.getByRole('button', { name: /^Compartilhar/ }).click()
  await expect.poll(() => page.evaluate(() => (window as unknown as { shared?: object }).shared)).toEqual({
    title,
    text: `${title}: veja como é morar lá, por quem já morou`,
    url: 'http://127.0.0.1:4173/review?id=example1',
  })
})

test('visitors find the example, the questions and the way to publish', async ({ page }) => {
  await page.goto('/')
  await expect(page.getByText('Exemplo de avaliação')).toBeVisible()
  // The cities of the shortcuts must have the names of the location files
  for (const city of await page.getByRole('navigation', { name: 'Comece por' }).getByRole('link').all()) {
    const search = new URL((await city.getAttribute('href'))!, page.url()).searchParams
    const places = (await (await page.request.get('/locations/BR.txt')).text()).split('\n')
    const state = places.findIndex((line) => line.startsWith(`${search.get('state')}\t`))
    const next = places.findIndex((line, index) => index > state && /^\w/.test(line))
    expect(places.slice(state, next).map((line) => line.split('\t')[2])).toContain(search.get('city'))
  }
  await page.getByRole('link', { name: 'Avaliar um imóvel' }).click()
  await expect(page.getByText('para publicar sua avaliação')).toBeVisible()
  if (await page.getByRole('link', { name: 'Perguntas frequentes' }).isVisible()) {
    await page.getByRole('link', { name: 'Perguntas frequentes' }).click()
    await expect(page.getByRole('heading', { name: 'Perguntas frequentes' })).toBeInViewport()
  }
  await page.getByText('Preciso pagar alguma coisa?').click()
  await expect(page.getByText('Ler e publicar avaliações é grátis.')).toBeVisible()
})

test('explains why the login failed, stays logged in and logs out', async ({ page }) => {
  await page.goto('/login')
  await logIn(page, 'ana@example.com', 'Errada123')
  await expect(page.getByRole('alert')).toHaveText(/incorretos/)
  await logIn(page)
  await expect(feedTitle(page)).toBeVisible()
  await page.reload()
  await expect(feedTitle(page)).toBeVisible()
  await page.getByLabel('Perfil').click()
  await page.getByRole('button', { name: 'Sair' }).click()
  await expect(page.getByRole('heading', { name: 'Quem já morou conta como é' })).toBeVisible()
})

test('sends the email to choose a new password', async ({ page }) => {
  await page.goto('/login')
  await page.getByRole('link', { name: 'Esqueceu a senha?' }).click()
  await expect(page.getByRole('heading', { name: 'Redefinir senha' })).toBeVisible() // The login also has an email field
  await page.getByLabel('E-mail').fill('ana@example.com')
  await page.getByRole('button', { name: 'Enviar link' }).click()
  await expect(page.getByRole('status')).toHaveText(/e-mail/)
})

test('the feed shows the newest first and loads every review while scrolling', async ({ page }) => {
  await page.goto('/login')
  await logIn(page)
  const titles = page.locator('article h2')
  await expect(titles.first()).toHaveText('Apartamento claro perto do parque')
  await expect(async () => {
    await page.mouse.wheel(0, 3000)
    await expect(titles).toHaveCount(14, { timeout: 500 })
  }).toPass()
  await expect(titles.last()).toHaveText('Imóvel de exemplo 11')
  expect(new Set(await titles.allTextContents()).size).toBe(14)
})

test('a shared link asks for the login and then opens the review', async ({ page }) => {
  await page.goto('/review/example2')
  await logIn(page)
  await expect(page.getByRole('heading', { name: 'Casa de praia para fim de semana' })).toBeVisible()
  await expect(page).toHaveURL(/\/review\/example2$/)
  await expect(page).toHaveTitle('Casa de praia para fim de semana · Habitold')
  await expect(page.getByText('10 de jan. de 2025 – 15 de jan. de 2025')).toBeVisible()
  await expect(page.getByText('Recife, Pernambuco, Brasil')).toBeVisible()
  await expect(page.getByRole('link', { name: /Airbnb/ })).toHaveAttribute('href', 'https://www.airbnb.com/rooms/123')
})

test('opens a review from the feed, changes the photo and reads the comments', async ({ page }) => {
  await page.goto('/login')
  await logIn(page)
  const card = page.locator('article').first()
  const { height } = (await card.boundingBox())!
  // Anywhere in the card, not only on the title
  for (const y of [60, height - 70]) {
    await card.click({ position: { x: 40, y } })
    await expect(page).toHaveURL(/example1$/)
    await page.goBack()
  }
  await card.click()
  await expect(page.getByRole('heading', { level: 1, name: 'Apartamento claro perto do parque' })).toBeVisible()
  await page.getByRole('button', { name: 'Abrir a foto 2' }).click()
  const photos = page.getByRole('dialog')
  await expect(photos.getByText('2/3')).toBeVisible()
  await photos.getByRole('button', { name: 'Próxima foto' }).click()
  await expect(photos.getByText('3/3')).toBeVisible()
  await page.keyboard.press('Escape')
  await expect(photos).toHaveCount(0)
  await expect(page.getByRole('listitem').first()).toHaveText(/Caio Lima.*cachorro/)
  await expect(page.getByRole('listitem').last()).toHaveText(/Você.*10 kg/)
  await page.goBack()
  await expect(feedTitle(page)).toBeVisible()
})

test('comes back from a review to the same place in the feed', async ({ page }) => {
  await page.goto('/login')
  await logIn(page)
  const last = page.getByRole('link', { name: 'Imóvel de exemplo 11', exact: true })
  await expect(async () => {
    await page.mouse.wheel(0, 3000)
    await expect(last).toBeInViewport({ timeout: 500 })
  }).toPass()
  await last.click()
  await expect(page.getByRole('heading', { level: 1, name: 'Imóvel de exemplo 11' })).toBeVisible()
  await expect.poll(() => page.evaluate(() => scrollY)).toBe(0)
  await page.getByRole('link', { name: 'Voltar' }).click()
  await expect(last).toBeInViewport()
})

test('people blocked in the app are also hidden here', async ({ page }) => {
  await save(`users/${ids.ana}`, { id: ids.ana, name: 'Ana Souza', email: 'ana@example.com', blocked: { [ids.caio]: 'Caio Lima' } })
  await page.goto('/login')
  await logIn(page)
  await expect(page.getByText('Apartamento claro perto do parque')).toBeVisible()
  await expect(page.getByText('Casa de praia para fim de semana')).toHaveCount(0)
  await page.goto('/review/example1')
  await expect(page.getByRole('listitem')).toHaveCount(1)
})

test('what people write is never run as part of the page', async ({ page }) => {
  const attack = '<img src=x onerror="document.title=1"><b>oi</b>'
  await save('reviews/attack', review(ids.bia, 0, { title: attack, review: attack, listingUrl: 'javascript:alert(1)' }))
  await page.goto('/review/attack')
  await logIn(page)
  await expect(page.getByRole('heading', { level: 1 })).toHaveText(attack)
  await expect(page.locator('aside a')).toHaveCount(0)
})

test('tells when there is no connection and can try again', async ({ page }) => {
  await page.goto('/login')
  await page.route('**/documents:runQuery*', (route) => route.abort())
  await logIn(page)
  await expect(page.getByRole('heading', { name: 'Não foi possível carregar as avaliações' })).toBeVisible()
  await page.unroute('**/documents:runQuery*')
  await page.getByRole('button', { name: 'Tentar de novo' }).click()
  await expect(feedTitle(page)).toBeVisible()
})

test('deleted reviews and wrong addresses have an explanation', async ({ page }) => {
  await page.goto('/review/nothing')
  await logIn(page)
  await expect(page.getByRole('heading', { name: 'Avaliação indisponível' })).toBeVisible()
  await page.goto('/nothing')
  await expect(page.getByRole('heading', { name: 'Página não encontrada' })).toBeVisible()
})

test('changes the language and keeps the pages that Google Play needs', async ({ page, request }) => {
  await page.goto('/')
  await page.getByRole('button', { name: 'English' }).click()
  await expect(page.getByRole('link', { name: 'Create free account' })).toBeVisible()
  await page.reload()
  await page.getByRole('link', { name: 'Terms of use', exact: true }).click()
  await expect(page).toHaveURL(/\/en\/terms\.html$/)
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Terms of use')
  for (const path of ['privacy.html', 'terms.html', 'delete-account.html', 'en/privacy.html', 'app-ads.txt']) {
    expect(await (await request.get(`/${path}`)).text()).not.toContain('id="root"')
  }
})

test('photos can be changed in a card without opening the review', async ({ page }) => {
  await page.goto('/login')
  await logIn(page)
  const card = page.locator('article').first()
  await card.hover()
  await card.getByRole('button', { name: 'Próxima foto' }).click()
  await expect(card.getByText('2/3')).toBeVisible()
  await expect(feedTitle(page)).toBeVisible()
})

test('fits a phone', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 640 })
  await createAccount('Nome Muito Comprido '.repeat(4).trim(), 'longo@example.com')
  await save('reviews/long', review(ids.bia, 0, { title: 'palavra'.repeat(20), platform: 'Airbnb', type: 'Commercial Space' }))
  const fits = async () => {
    expect(await page.evaluate(() => document.documentElement.scrollWidth - innerWidth)).toBeLessThanOrEqual(0)
  }
  for (const path of ['/', '/signup', '/login']) {
    await page.goto(path)
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
    await fits()
  }
  await logIn(page, 'longo@example.com')
  await expect(feedTitle(page)).toBeVisible()
  await fits()
  for (const path of ['/review/long', '/new', '/search', '/favorites', '/my-reviews', '/settings']) {
    await page.goto(path)
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
    await fits()
  }
})

const DATABASE = 'http://127.0.0.1:8080/v1/projects/demo-rental-review/databases/(default)/documents'
async function saved(path: string) {
  const answer = await fetch(`${DATABASE}/${path}`, { headers: { Authorization: 'Bearer owner' } })
  return answer.ok ? (await answer.json()).fields : null
}
/** What visitors can read of a review. */
const shownIn = ({ userId, likesIds, comments, favoriteIdsUsers, ...shown }: Record<string, unknown>) => shown
const idsIn = (field: { arrayValue: { values?: { stringValue: string }[] } }) =>
  (field.arrayValue.values ?? []).map((value) => value.stringValue)

async function choose(page: Page, label: string, typed: string, option: string) {
  const field = page.getByRole('combobox', { name: label })
  await expect(field).toBeEnabled()
  await field.click()
  await field.fill(typed)
  await page.getByRole('option', { name: option, exact: true }).click()
  await expect(field).toHaveValue(option)
}

async function open(page: Page, path: string) {
  await page.goto('/login')
  await logIn(page)
  await expect(page.getByLabel('Perfil')).toBeVisible()
  if (path !== '/') await page.goto(path)
}

test('likes and saves from the feed, and finds it in the favorites', async ({ page }) => {
  await open(page, '/')
  const card = page.locator('article').nth(1)
  const like = card.getByRole('button', { name: /^Curtir/ })
  await like.click()
  await expect(like).toHaveText('2')
  await expect(like).toHaveAttribute('aria-pressed', 'true')
  await card.getByRole('button', { name: /^Salvar/ }).click()
  await expect.poll(async () => idsIn((await saved('reviews/example2')).likesIds)).toEqual([ids.bia, ids.ana])
  await expect.poll(async () => idsIn((await saved('reviews/example2')).favoriteIdsUsers)).toEqual([ids.ana])

  await page.getByRole('link', { name: 'Favoritos' }).first().click()
  await expect(page.locator('article h2')).toHaveText(['Casa de praia para fim de semana'])
  await page.getByRole('button', { name: /^Curtir/ }).click()
  await expect.poll(async () => idsIn((await saved('reviews/example2')).likesIds)).toEqual([ids.bia])
})

test('a like that could not be saved is undone', async ({ page }) => {
  await open(page, '/')
  const like = page.locator('article').first().getByRole('button', { name: /^Curtir/ })
  await expect(like).toHaveText('2')
  await page.route('**/documents:commit*', (route) => route.abort())
  await like.click()
  await expect(page.locator('.message p')).toBeVisible()
  await expect(like).toHaveText('2')
  await expect(like).toHaveAttribute('aria-pressed', 'true')
})

test('what is done in the review also changes the list left behind', async ({ page }) => {
  await open(page, '/')
  await page.getByRole('link', { name: 'Casa de praia para fim de semana', exact: true }).click()
  await expect(page.getByRole('heading', { level: 1, name: 'Casa de praia para fim de semana' })).toBeVisible()
  await page.getByRole('button', { name: /^Curtir/ }).click()
  await page.getByLabel('Escreva um comentário…').fill('Tem estacionamento?')
  await page.getByRole('button', { name: 'Enviar comentário' }).click()
  await expect(page.getByRole('listitem')).toHaveText(/Você.*Tem estacionamento\?/)
  await expect(page.getByLabel('Escreva um comentário…')).toHaveValue('')
  const [comment] = (await saved('reviews/example2')).comments.arrayValue.values
  expect(comment.mapValue.fields).toEqual({
    userId: { stringValue: ids.ana },
    userName: { stringValue: 'Ana Souza' },
    comment: { stringValue: 'Tem estacionamento?' },
    timestamp: { timestampValue: expect.any(String) },
  })
  await page.getByRole('link', { name: 'Voltar' }).click()
  const card = page.locator('article').nth(1)
  await expect(card.getByRole('button', { name: /^Curtir/ })).toHaveText('2')
  await expect(card.getByRole('link', { name: /^Comentários \(1\)/ })).toBeVisible()
})

test('searches a city, filters, and keeps the search when coming back', async ({ page }) => {
  await open(page, '/search')
  await expect(page.getByRole('button', { name: 'Buscar', exact: true })).toBeDisabled()
  await choose(page, 'País', 'brasi', 'Brasil')
  await choose(page, 'Estado', 'pernam', 'Pernambuco')
  await choose(page, 'Cidade', 'recife', 'Recife')
  await page.getByRole('button', { name: 'Buscar', exact: true }).click()
  await expect(page.locator('article h2')).toHaveText(['Casa de praia para fim de semana'])

  await save('reviews/regular', review(ids.bia, 5, { title: 'Aluguel no Recife', address: PLACES.recife }))
  await page.getByRole('button', { name: 'Buscar', exact: true }).click()
  await expect(page.locator('article h2')).toHaveText(['Aluguel no Recife', 'Casa de praia para fim de semana'])
  await page.getByRole('button', { name: 'Airbnb', exact: true }).click()
  await expect(page.locator('article h2')).toHaveText(['Casa de praia para fim de semana'])
  await page.locator('article h2 a').click()
  await page.getByRole('link', { name: 'Voltar' }).click()
  await expect(page.locator('article h2')).toHaveText(['Casa de praia para fim de semana'])
  await page.reload()
  await expect(page.getByRole('combobox', { name: 'Cidade' })).toHaveValue('Recife')
  await expect(page.locator('article h2')).toHaveText(['Casa de praia para fim de semana'])

  await choose(page, 'Cidade', 'olinda', 'Olinda')
  await page.keyboard.press('Tab')
  await page.getByRole('button', { name: 'Buscar', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Nenhuma avaliação em Olinda' })).toBeVisible()
})

test('on a phone the search goes down to the results', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 700 })
  await open(page, '/search')
  await choose(page, 'País', 'brasil', 'Brasil')
  await choose(page, 'Estado', 'são paulo', 'São Paulo')
  await choose(page, 'Cidade', 'campinas', 'Campinas')
  await page.getByRole('button', { name: 'Buscar', exact: true }).click()
  await expect(page.locator('article').first()).toBeInViewport({ ratio: 0.5 })
})

test('chooses the city only with the keyboard', async ({ page }) => {
  await open(page, '/search')
  for (const [label, typed, option] of [['País', 'brasil', 'Brasil'], ['Estado', 'sao p', 'São Paulo'], ['Cidade', 'campinas', 'Campinas']]) {
    const field = page.getByRole('combobox', { name: label })
    await expect(field).toBeEnabled()
    await field.focus()
    await page.keyboard.type(typed)
    await page.keyboard.press('Enter')
    await expect(field).toHaveValue(option)
  }
  await page.keyboard.press('Tab')
  await page.keyboard.press('Enter')
  await expect(page.getByRole('heading', { name: 'Avaliações em Campinas' })).toBeVisible()
  await expect(page.locator('article').first()).toBeVisible()
})

test('publishes a review with photos, as the app does', async ({ page }) => {
  await open(page, '/new')
  const publish = page.getByRole('button', { name: 'Publicar avaliação' })
  await publish.click()
  await expect(page.getByText('Dê um título à avaliação')).toBeVisible()
  await expect(page.getByText('Escolha a cidade')).toBeVisible()

  await page.getByLabel('Dar nota 4 de 5').check({ force: true })
  await page.getByLabel('Título').fill('Estúdio perto da praia')
  await page.getByLabel('Como foi morar lá?').fill('Claro e ventilado.')
  await page.getByLabel('Adicionar fotos').setInputFiles(['../docs/icon.png', '../docs/house.webp'])
  await expect(page.getByAltText('Foto 2')).toBeVisible()
  await page.getByLabel('Adicionar fotos').setInputFiles({ name: 'texto.png', mimeType: 'image/png', buffer: Buffer.from('no') })
  await expect(page.locator('.message p')).toHaveText(/texto\.png/)
  await page.getByRole('button', { name: 'Remover foto 1' }).click()
  await page.getByText('Estúdio', { exact: true }).click()
  await choose(page, 'País', 'brasil', 'Brasil')
  await choose(page, 'Estado', 'pernambuco', 'Pernambuco')
  await choose(page, 'Cidade', 'recife', 'Recife')
  await page.getByLabel('Rua').fill('Rua da Aurora')
  await page.getByLabel('Número').fill('12')
  await page.getByLabel('Início').fill('2024-03-01')
  await page.getByLabel('Término').fill('2024-02-01')
  await publish.click()
  await expect(page.getByText('O término precisa ser depois do início')).toBeVisible()
  await page.getByLabel('Término').fill('2025-02-01')
  await publish.click()

  await expect(page.getByRole('heading', { level: 1, name: 'Estúdio perto da praia' })).toBeVisible()
  await expect(page.getByText('Rua da Aurora, 12, Recife, Pernambuco, Brasil')).toBeVisible()
  const document = await saved(`reviews/${page.url().split('/').pop()}`)
  expect(Object.keys(document).sort()).toEqual([
    'address', 'comments', 'endDate', 'favoriteIdsUsers', 'imageUri', 'likesIds', 'listingUrl', 'platform', 'rating', 'review',
    'startDate', 'timestamp', 'title', 'type', 'userId',
  ])
  expect(document).toMatchObject({
    type: { stringValue: 'Studio' }, rating: { integerValue: '4' }, userId: { stringValue: ids.ana },
    startDate: { stringValue: '2024-03-01' }, timestamp: { timestampValue: expect.any(String) },
  })
  expect(document.imageUri.arrayValue.values).toHaveLength(1)
  const { city, state, country } = document.address.mapValue.fields
  expect(Number(city.mapValue.fields.id.integerValue)).toBeGreaterThan(0)
  expect(state.mapValue.fields).toEqual({
    countryCode: { stringValue: 'BR' }, name: { stringValue: 'Pernambuco' }, iso2: { stringValue: 'PE' },
  })
  expect(country.mapValue.fields.iso3).toEqual({ stringValue: 'BRA' })
  expect(await saved(`publicReviews/${page.url().split('/').pop()}`)).toEqual(shownIn(document))
  await page.goto('/')
  await expect(page.locator('article h2').first()).toHaveText('Estúdio perto da praia')
})

test('what was being written is kept when leaving the page', async ({ page }) => {
  await open(page, '/new')
  await page.getByLabel('Título').fill('Ainda não terminei')
  await page.getByRole('link', { name: 'Início' }).first().click()
  await expect(page.locator('article').first()).toBeVisible()
  await page.getByRole('link', { name: 'Avaliar' }).first().click()
  await expect(page.getByLabel('Título')).toHaveValue('Ainda não terminei')
  await page.getByRole('button', { name: 'Começar de novo' }).click()
  await expect(page.getByLabel('Título')).toHaveValue('')
})

test('edits only what is in the form', async ({ page }) => {
  await save('reviews/example3', review(ids.ana, 200, {
    title: 'Quarto pequeno', type: 'Room', likesIds: [ids.bia], favoriteIdsUsers: [ids.caio], imageUri: ['https://example.com/a.jpg'],
    address: { street: 'Rua do Sol', zip: '13000', ...PLACES.recife },
  }))
  const before = await saved('reviews/example3')
  await open(page, '/my-reviews')
  await expect(page.locator('article')).toHaveCount(1)
  await page.getByRole('link', { name: /^Editar avaliação/ }).click()
  await expect(page.getByRole('combobox', { name: 'Cidade' })).toHaveValue('Recife')
  await page.getByLabel('Título').fill('Quarto reformado')
  await page.getByText('Airbnb', { exact: true }).click()
  await page.getByLabel(/^Link do anúncio/).fill('airbnb.com.br/rooms/55?check_in=1')
  await page.getByRole('button', { name: 'Salvar alterações' }).click()
  await expect(page.getByRole('heading', { level: 1, name: 'Quarto reformado' })).toBeVisible()
  const after = await saved('reviews/example3')
  for (const field of ['likesIds', 'favoriteIdsUsers', 'userId', 'timestamp', 'imageUri', 'startDate', 'type']) {
    expect(after[field], field).toEqual(before[field])
  }
  expect(after.listingUrl.stringValue).toBe('https://www.airbnb.com/rooms/55')
  expect(after.address.mapValue.fields).toEqual({ ...before.address.mapValue.fields, street: { stringValue: '' } })
})

test('deletes a review only after confirming', async ({ page }) => {
  await open(page, '/my-reviews')
  const remove = page.getByRole('button', { name: /^Excluir avaliação/ })
  await remove.click()
  await page.getByRole('button', { name: 'Cancelar' }).click()
  await expect(page.getByRole('dialog')).toHaveCount(0)
  expect(await saved('reviews/example3')).not.toBeNull()
  await remove.click()
  await page.getByRole('button', { name: 'Excluir', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Você ainda não tem avaliações' })).toBeVisible()
  expect(await saved('reviews/example3')).toBeNull()
  expect(await saved('publicReviews/example3')).toBeNull()
})

test('reviews of other people cannot be edited or deleted', async ({ page }) => {
  await open(page, '/review/example1/edit')
  await expect(page.getByRole('heading', { name: 'Avaliação indisponível' })).toBeVisible()
  await page.goto('/review/example1')
  await expect(page.getByRole('button', { name: /^Curtir/ })).toBeVisible()
  await expect(page.getByRole('link', { name: /^Editar/ })).toHaveCount(0)
  await expect(page.getByRole('button', { name: /^Excluir/ })).toHaveCount(0)
})

async function allIn(collection: string) {
  const answer = await fetch(`${DATABASE}/${collection}?pageSize=300`, { headers: { Authorization: 'Bearer owner' } })
  return ((await answer.json()).documents ?? []) as { name: string; fields: Record<string, any> }[]
}

test('reports a review and a comment', async ({ page }) => {
  await open(page, '/review/example1')
  await page.getByLabel(/^Opções da avaliação/).click()
  await page.getByRole('button', { name: 'Denunciar avaliação' }).click()
  const send = page.getByRole('button', { name: 'Enviar denúncia' })
  await expect(send).toBeDisabled()
  await page.getByLabel('Spam ou propaganda').check()
  await send.click()
  await expect(page.getByText('Agradecemos o aviso.')).toBeVisible()
  await expect(page.getByRole('dialog')).toHaveCount(0)

  await expect(page.getByLabel(/^Opções do comentário/)).toHaveCount(1) // Not in her own comment
  await page.getByLabel('Opções do comentário: Caio Lima').click()
  await page.getByRole('button', { name: 'Denunciar comentário' }).click()
  await page.getByLabel('Mostra dados pessoais').check()
  await send.click()
  await expect.poll(async () => (await allIn('reports')).length).toBe(2)
  const reports = (await allIn('reports')).map(({ fields }) => fields)
  const common = { reporterId: { stringValue: ids.ana }, reviewId: { stringValue: 'example1' }, timestamp: { timestampValue: expect.any(String) } }
  expect(reports).toContainEqual({
    ...common, reportedUserId: { stringValue: ids.bia }, comment: { stringValue: '' }, reason: { stringValue: 'Spam or advertising' },
  })
  expect(reports).toContainEqual({
    ...common, reportedUserId: { stringValue: ids.caio }, comment: { stringValue: 'O condomínio aceita cachorro?' },
    reason: { stringValue: 'Shows personal information' },
  })
})

test('blocks from a comment, stops seeing the person and unblocks', async ({ page }) => {
  await open(page, '/')
  const caio = page.getByRole('link', { name: 'Casa de praia para fim de semana', exact: true })
  await expect(caio).toBeVisible()
  await page.getByRole('link', { name: 'Apartamento claro perto do parque', exact: true }).click()
  await page.getByLabel('Opções do comentário: Caio Lima').click()
  await page.getByRole('button', { name: 'Bloquear usuário' }).click()
  await expect(page.getByRole('heading', { name: 'Bloquear Caio Lima?' })).toBeVisible()
  await page.getByRole('button', { name: 'Bloquear', exact: true }).click()
  await expect(page.getByRole('listitem')).toHaveCount(1)
  await page.getByRole('link', { name: 'Voltar' }).click()
  await expect(page.locator('article').first()).toBeVisible()
  await expect(caio).toHaveCount(0) // In the list that was already loaded
  expect((await saved(`users/${ids.ana}`)).email.stringValue).toBe('ana@example.com')

  await page.getByLabel('Perfil').click()
  await page.getByRole('link', { name: 'Configurações' }).click()
  await page.getByRole('button', { name: 'Desbloquear: Caio Lima' }).click()
  await expect(page.getByText('Você não bloqueou ninguém.')).toBeVisible()
  await page.goBack()
  await expect(caio).toBeVisible()
})

test('blocks who wrote a review', async ({ page }) => {
  await open(page, '/review/example2')
  await page.getByLabel(/^Opções da avaliação/).click()
  await page.getByRole('button', { name: 'Bloquear quem escreveu' }).click()
  await page.getByRole('button', { name: 'Cancelar' }).click()
  expect((await saved(`users/${ids.ana}`)).blocked).toBeUndefined()
  await page.getByLabel(/^Opções da avaliação/).click()
  await page.getByRole('button', { name: 'Bloquear quem escreveu' }).click()
  await page.getByRole('button', { name: 'Bloquear', exact: true }).click()
  await expect(feedTitle(page)).toBeVisible()
  await expect(page.getByText('Apartamento claro perto do parque')).toBeVisible()
  await expect(page.getByText('Casa de praia para fim de semana')).toHaveCount(0)
})

test('deletes the account and all that the person left, and nothing else', async ({ page }) => {
  const mine = { userId: ids.ana, userName: 'Ana Souza', timestamp: new Date() }
  const other = { userId: ids.bia, userName: 'Bia Rocha', comment: 'Fica', timestamp: new Date() }
  await save('reviews/marked', review(ids.caio, 5, {
    title: 'Com marcas', likesIds: [ids.bia, ids.ana], favoriteIdsUsers: [ids.ana],
    comments: [{ ...mine, comment: 'Um' }, other, { ...mine, comment: 'Dois' }],
  }))
  await save('reports/hers', { reporterId: ids.ana, reason: 'x' })
  await save('reports/about', { reporterId: ids.bia, reportedUserId: ids.ana, reason: 'x' })
  // More than one page to clean
  await Promise.all(Array.from({ length: 101 }, (_, index) => save(`reviews/a${index}`, review(ids.bia, 9000, { likesIds: [] }))))
  const before = (await allIn('reviews')).length

  await open(page, '/')
  await page.goto('/settings')
  await page.getByRole('button', { name: 'Excluir conta' }).click()
  const dialog = page.getByRole('dialog')
  const confirm = dialog.getByRole('button', { name: 'Excluir conta' })
  await expect(confirm).toBeDisabled()
  await dialog.getByLabel('Senha').fill('Errada123')
  await confirm.click()
  await expect(dialog.getByRole('alert')).toHaveText(/incorretos/)
  expect(await saved('reviews/example3')).not.toBeNull()
  await dialog.getByLabel('Senha').fill(PASSWORD)
  await confirm.click()
  await expect(page.getByText('Sua conta foi excluída')).toBeVisible()
  await expect(page.getByRole('heading', { name: 'Quem já morou conta como é' })).toBeVisible()

  const reviews = await allIn('reviews')
  expect(reviews).toHaveLength(before - 1) // Only example3 was hers
  expect(JSON.stringify(reviews)).not.toContain(ids.ana)
  expect(await saved('publicReviews/example3')).toBeNull()
  expect(await saved('publicReviews/example1')).not.toBeNull()
  const marked = await saved('reviews/marked')
  expect(idsIn(marked.likesIds)).toEqual([ids.bia])
  expect(marked.comments.arrayValue.values).toHaveLength(1)
  expect(await saved(`users/${ids.ana}`)).toBeNull()
  expect((await allIn('reports')).map(({ name }) => name.split('/').pop())).toEqual(['about'])
  await page.goto('/login')
  await logIn(page)
  await expect(page.getByRole('alert')).toHaveText(/incorretos/)
})

test('asks for the email to change the password', async ({ page }) => {
  await open(page, '/')
  await page.goto('/settings')
  await page.getByRole('button', { name: 'Enviar link' }).click()
  await expect(page.getByText('Enviamos um link para o seu e-mail')).toBeVisible()
  const answer = await fetch('http://127.0.0.1:9099/emulator/v1/projects/demo-rental-review/oobCodes')
  expect((await answer.json()).oobCodes.at(-1)).toMatchObject({ email: 'ana@example.com', requestType: 'PASSWORD_RESET' })
})
