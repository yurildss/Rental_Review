// Deletes the photos in Cloudinary that no review uses: of deleted reviews and accounts, removed in
// an edit, or of reviews that were never published. Run every day by .github/workflows/photos.yml.
//
// It cannot be done by the app: that would need the Cloudinary secret inside it, and would let
// someone put another person's photo in their own review and delete it.
//
// It only counts, unless DELETE_PHOTOS is "true". The logs are public, so they never name a photo.
import { createSign } from 'node:crypto'
import { pathToFileURL } from 'node:url'

const DAY = 24 * 60 * 60 * 1000
const BATCH = 20
// That Cloudinary puts in every new account
const SAMPLES = /^(samples\/|cld-sample|main-sample$|sample$)/

/** The id in Cloudinary of a photo saved in a review, or null when it is hosted somewhere else. */
export function photoId(url, cloud) {
  const start = `https://res.cloudinary.com/${cloud}/image/upload/`
  const secure = String(url).replace(/^http:/, 'https:')
  if (!secure.startsWith(start)) return null
  const id = secure.slice(start.length).split(/[?#]/)[0].match(/^(?:.*\/)?v\d+\/(.+?)(?:\.\w+)?$/)?.[1]
  // Taking it as unused would delete it
  if (!id) throw new Error('A review has a photo with an address in an unknown format')
  return decodeURIComponent(id)
}

const folderOf = photo => photo.asset_folder || photo.public_id.split('/').slice(0, -1).join('/')

/** The ids to delete, or an error when something looks wrong. */
export function unusedPhotos(photos, used, now = Date.now()) {
  const stored = photos.filter(photo => !SAMPLES.test(photo.public_id))
  const inUse = stored.filter(photo => used.has(photo.public_id))
  // Otherwise the reviews were not read well, or are from another account
  if (inUse.length === 0 || inUse.length < used.size / 2) {
    throw new Error(`Only ${inUse.length} of the ${used.size} photos in reviews were found in Cloudinary`)
  }
  // The account may have other things, in other folders
  const folders = new Set(inUse.map(folderOf))
  return stored
    .filter(photo => !used.has(photo.public_id) && folders.has(folderOf(photo)))
    // The newest may be of a review that is still being published
    .filter(photo => now - Date.parse(photo.created_at) > DAY)
    .map(photo => photo.public_id)
}

/** How many photos each folder has, without the names, to understand what is left alone. */
export function summary(photos, used, now = Date.now()) {
  const groups = Map.groupBy(photos, photo => SAMPLES.test(photo.public_id) ? null : folderOf(photo))
  return [...groups].map(([folder, all], i) => {
    const name = folder === null ? "Cloudinary's samples" : folder === '' ? 'Outside folders' : `Folder ${i + 1}`
    const inReviews = all.filter(photo => used.has(photo.public_id)).length
    const recent = all.filter(photo => now - Date.parse(photo.created_at) <= DAY).length
    const months = all.map(photo => photo.created_at.slice(0, 7)).sort()
    return `- ${name}: ${all.length}, in reviews ${inReviews}, from the last day ${recent}, sent from ${months[0]} to ${months.at(-1)}`
  })
}

async function request(url, options) {
  const response = await fetch(url, options)
  // Without the body, which could have something private
  if (!response.ok) throw new Error(`${new URL(url).host} answered ${response.status}`)
  return response.json()
}

async function googleToken(account) {
  const encode = value => Buffer.from(JSON.stringify(value)).toString('base64url')
  const now = Math.floor(Date.now() / 1000)
  const unsigned = `${encode({ alg: 'RS256', typ: 'JWT' })}.${encode({
    iss: account.client_email,
    scope: 'https://www.googleapis.com/auth/datastore',
    aud: 'https://oauth2.googleapis.com/token',
    iat: now,
    exp: now + 600
  })}`
  const signature = createSign('RSA-SHA256').update(unsigned).sign(account.private_key, 'base64url')
  const answer = await request('https://oauth2.googleapis.com/token', {
    method: 'POST',
    body: new URLSearchParams({
      grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer',
      assertion: `${unsigned}.${signature}`
    })
  })
  return answer.access_token
}

/** The addresses of the photos in every review. Old reviews have a single one, not a list. */
export async function reviewPhotos(project, token, host = 'https://firestore.googleapis.com', pageSize = 300) {
  const urls = []
  let pageToken = ''
  do {
    const query = new URLSearchParams({ pageSize, pageToken, 'mask.fieldPaths': 'imageUri' })
    const page = await request(
      `${host}/v1/projects/${project}/databases/(default)/documents/reviews?${query}`,
      { headers: { Authorization: `Bearer ${token}` } }
    )
    for (const { fields } of page.documents ?? []) {
      const saved = fields?.imageUri
      const values = saved?.arrayValue ? saved.arrayValue.values ?? [] : [saved]
      urls.push(...values.map(value => value?.stringValue).filter(Boolean))
    }
    pageToken = page.nextPageToken ?? ''
  } while (pageToken)
  return urls
}

function cloudinary(cloud, key, secret) {
  const url = `https://api.cloudinary.com/v1_1/${cloud}/resources/image/upload`
  const headers = { Authorization: `Basic ${Buffer.from(`${key}:${secret}`).toString('base64')}` }
  return {
    async photos() {
      const photos = []
      let cursor = ''
      do {
        const page = await request(`${url}?max_results=500${cursor && `&next_cursor=${cursor}`}`, { headers })
        photos.push(...page.resources)
        cursor = page.next_cursor ?? ''
      } while (cursor)
      return photos
    },
    async delete(ids) {
      let deleted = 0
      for (let i = 0; i < ids.length; i += BATCH) {
        // Invalidate takes them out of the copies near the users too
        const query = new URLSearchParams({ invalidate: 'true' })
        ids.slice(i, i + BATCH).forEach(id => query.append('public_ids[]', id))
        const answer = await request(`${url}?${query}`, { method: 'DELETE', headers })
        deleted += Object.values(answer.deleted).filter(result => result === 'deleted').length
      }
      return deleted
    }
  }
}

export async function main(env = process.env, log = console.log) {
  const { CLOUDINARY_CLOUD: cloud, CLOUDINARY_API_KEY: key, CLOUDINARY_API_SECRET: secret } = env
  const willDelete = env.DELETE_PHOTOS === 'true'
  const max = Number(env.MAX_DELETIONS || 100)
  if (!key || !secret || !env.FIREBASE_SERVICE_ACCOUNT) {
    if (willDelete) throw new Error('The keys are missing')
    return log('::warning::Nothing was checked: the keys are not in the secrets of the repository yet')
  }

  const storage = cloudinary(cloud, key, secret)
  // Before the reviews: a photo sent in between must not look unused
  const photos = await storage.photos()
  let account
  try {
    account = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT)
  } catch {
    // The original error quotes the key
    throw new Error('FIREBASE_SERVICE_ACCOUNT is not the whole JSON file')
  }
  const urls = await reviewPhotos(account.project_id, await googleToken(account))
  const used = new Set(urls.map(url => photoId(url, cloud)).filter(Boolean))
  const unused = unusedPhotos(photos, used)

  log(`Photos in Cloudinary: ${photos.length}. In reviews: ${used.size}. Unused for over a day: ${unused.length}`)
  for (const line of summary(photos, used)) log(line)
  if (unused.length > max) throw new Error(`More than the limit of ${max}, so nothing was deleted`)
  if (!willDelete) return log('Only counting: nothing was deleted')
  log(`Deleted: ${await storage.delete(unused)}`)
}

if (import.meta.url === pathToFileURL(process.argv[1] ?? '').href) await main()
