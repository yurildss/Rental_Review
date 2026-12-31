import { isReal } from './firebase'

export const MAX_PHOTOS = 10
const CLOUDINARY = 'https://api.cloudinary.com/v1_1/dgfwjjbx8/image/upload'

/**
 * A smaller copy, faster to send. Drawing it again also leaves out where the photo was taken, which
 * phones write inside the file. Fails when the browser cannot open the file as a photo.
 */
export async function shrinkPhoto(file: Blob, maxSide = 2000, quality = 0.85): Promise<Blob> {
  const image = await createImageBitmap(file)
  const scale = Math.min(1, maxSide / Math.max(image.width, image.height))
  const canvas = document.createElement('canvas')
  canvas.width = Math.max(1, Math.round(image.width * scale))
  canvas.height = Math.max(1, Math.round(image.height * scale))
  const context = canvas.getContext('2d')!
  context.fillStyle = '#fff' // Behind transparent images
  context.fillRect(0, 0, canvas.width, canvas.height)
  context.drawImage(image, 0, 0, canvas.width, canvas.height)
  image.close()
  return new Promise((resolve, reject) =>
    canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error('Photo not converted'))), 'image/jpeg', quality),
  )
}

export async function sendToCloudinary(photo: Blob): Promise<string> {
  const body = new FormData()
  body.append('upload_preset', 'reviewsImages')
  body.append('file', photo, 'photo.jpg')
  const response = await fetch(CLOUDINARY, { method: 'POST', body })
  const answer = response.ok ? await response.json() : undefined
  if (typeof answer?.secure_url !== 'string') throw new Error(`Photo not sent: ${response.status}`)
  return answer.secure_url
}

/** With the local emulators nothing is sent: a very small copy is saved in the review itself. */
const keepInReview = async (photo: Blob) => {
  const small = await shrinkPhoto(photo, 480, 0.6)
  return new Promise<string>((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(reader.result as string)
    reader.onerror = () => reject(reader.error)
    reader.readAsDataURL(small)
  })
}

const sent = new WeakMap<Blob, string>()

/** A photo that was already sent, before something else failed, is not sent again. */
export async function uploadPhoto(photo: Blob): Promise<string> {
  const url = sent.get(photo) ?? (await (isReal ? sendToCloudinary : keepInReview)(photo))
  sent.set(photo, url)
  return url
}
