import { expect, test, type Page } from '@playwright/test'
import { createAccount, PASSWORD, review, save, seed } from '../demo/seed.mjs'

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
  for (const y of [60, height - 10]) {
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
  const last = page.getByRole('link', { name: 'Imóvel de exemplo 11' })
  await expect(async () => {
    await page.mouse.wheel(0, 3000)
    await expect(last).toBeInViewport({ timeout: 500 })
  }).toPass()
  await last.click()
  await expect(page.getByRole('heading', { level: 1, name: 'Imóvel de exemplo 11' })).toBeVisible()
  await expect.poll(() => page.evaluate(() => scrollY)).toBe(0)
  await page.getByRole('link', { name: 'Avaliações recentes' }).click()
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
  await expect(page.locator('article a')).toHaveCount(0)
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
  await page.getByRole('link', { name: 'Terms of use' }).click()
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
  await page.goto('/review/long')
  await expect(page.getByRole('heading', { level: 1 })).toBeVisible()
  await fits()
})
