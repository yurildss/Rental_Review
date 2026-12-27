import assert from 'node:assert/strict'
import { generateKeyPairSync } from 'node:crypto'
import { afterEach, test } from 'node:test'
import { main, photoId, summary, unusedPhotos } from './clean_photos.mjs'

const OLD = '2020-01-01T00:00:00Z'
const photo = (id, created_at = OLD, extra = {}) => ({ public_id: id, created_at, ...extra })
const address = id => `https://res.cloudinary.com/cloud/image/upload/v123/${id}.jpg`

test('finds the id in the address of a photo', () => {
  assert.equal(photoId(address('abc'), 'cloud'), 'abc')
  assert.equal(photoId(address('reviews/my%20flat.v2'), 'cloud'), 'reviews/my flat.v2')
  assert.equal(photoId('http://res.cloudinary.com/cloud/image/upload/c_fill,w_10/v1/abc.png', 'cloud'), 'abc')
  assert.equal(photoId(address('abc'), 'other'), null)
  assert.equal(photoId('content://media/1', 'cloud'), null)
  assert.throws(() => photoId('https://res.cloudinary.com/cloud/image/upload/abc.jpg', 'cloud'))
})

test('takes only old photos that no review uses', () => {
  const photos = [photo('used'), photo('unused'), photo('new', new Date().toISOString()), photo('cld-sample-2'), photo('samples/x')]
  assert.deepEqual(unusedPhotos(photos, new Set(['used'])), ['unused'])
})

test('leaves the folders without photos of reviews alone', () => {
  const photos = [photo('reviews/used'), photo('reviews/unused'), photo('logos/a'), photo('b', OLD, { asset_folder: 'site' })]
  assert.deepEqual(unusedPhotos(photos, new Set(['reviews/used'])), ['reviews/unused'])
})

test('counts by folder without naming it', () => {
  const photos = [photo('private/used'), photo('private/b'), photo('c'), photo('cld-sample')]
  assert.deepEqual(summary(photos, new Set(['private/used'])), [
    '- Folder 1: 2, in reviews 1, from the last day 0, sent from 2020-01 to 2020-01',
    '- Outside folders: 1, in reviews 0, from the last day 0, sent from 2020-01 to 2020-01',
    "- Cloudinary's samples: 1, in reviews 0, from the last day 0, sent from 2020-01 to 2020-01"
  ])
})

test('stops when the photos of the reviews are not found', () => {
  assert.throws(() => unusedPhotos([photo('a')], new Set()))
  assert.throws(() => unusedPhotos([photo('a'), photo('x')], new Set(['a', 'b', 'c'])))
})

const realFetch = globalThis.fetch
afterEach(() => { globalThis.fetch = realFetch })

const { privateKey } = generateKeyPairSync('rsa', { modulusLength: 2048 })
const env = {
  CLOUDINARY_CLOUD: 'cloud',
  CLOUDINARY_API_KEY: 'key',
  CLOUDINARY_API_SECRET: 'secret',
  FIREBASE_SERVICE_ACCOUNT: JSON.stringify({
    project_id: 'project',
    client_email: 'reader@example.com',
    private_key: privateKey.export({ type: 'pkcs8', format: 'pem' })
  })
}

/** Two pages of photos and of reviews. Returns the ids that were deleted. */
function fakeServices({ firestoreStatus = 200 } = {}) {
  const deleted = []
  globalThis.fetch = async (url, options = {}) => {
    const { host, searchParams } = new URL(url)
    const answer = (body, status = 200) => new Response(JSON.stringify(body), { status })
    if (host === 'oauth2.googleapis.com') return answer({ access_token: 'token' })
    if (host === 'firestore.googleapis.com') {
      if (searchParams.get('pageToken')) {
        return answer({ documents: [{ fields: { imageUri: { stringValue: address('single') } } }, {}] }, firestoreStatus)
      }
      const values = [{ stringValue: address('listed') }]
      return answer({ documents: [{ fields: { imageUri: { arrayValue: { values } } } }], nextPageToken: '2' })
    }
    assert.equal(host, 'api.cloudinary.com')
    if (options.method === 'DELETE') {
      const ids = searchParams.getAll('public_ids[]')
      deleted.push(...ids)
      return answer({ deleted: Object.fromEntries(ids.map(id => [id, 'deleted'])) })
    }
    return searchParams.get('next_cursor')
      ? answer({ resources: [photo('single'), photo('unused2')] })
      : answer({ resources: [photo('listed'), photo('unused1')], next_cursor: 'next' })
  }
  return deleted
}

async function run(changes) {
  const lines = []
  await main({ ...env, ...changes }, line => lines.push(line))
  return lines.join('\n')
}

test('only counts by default', async () => {
  const deleted = fakeServices()
  const log = await run()
  assert.match(log, /Cloudinary: 4\. In reviews: 2\. Unused for over a day: 2/)
  assert.doesNotMatch(log, /unused1/)
  assert.deepEqual(deleted, [])
})

test('deletes the unused when told to', async () => {
  const deleted = fakeServices()
  assert.match(await run({ DELETE_PHOTOS: 'true' }), /Deleted: 2/)
  assert.deepEqual(deleted, ['unused1', 'unused2'])
})

test('deletes nothing above the limit or when a page of reviews fails', async () => {
  let deleted = fakeServices()
  await assert.rejects(run({ DELETE_PHOTOS: 'true', MAX_DELETIONS: '1' }), /limit of 1/)
  assert.deepEqual(deleted, [])
  deleted = fakeServices({ firestoreStatus: 503 })
  await assert.rejects(run({ DELETE_PHOTOS: 'true' }), /answered 503/)
  assert.deepEqual(deleted, [])
})

test('without the keys, warns while counting and fails when it should delete', async () => {
  fakeServices()
  assert.match(await run({ CLOUDINARY_API_KEY: '' }), /::warning::/)
  await assert.rejects(run({ CLOUDINARY_API_KEY: '', DELETE_PHOTOS: 'true' }))
  await assert.rejects(run({ FIREBASE_SERVICE_ACCOUNT: 'secret text' }), error => !error.message.includes('secret text'))
})
