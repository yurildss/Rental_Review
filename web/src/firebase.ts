import { initializeApp } from 'firebase/app'
import { connectAuthEmulator, getAuth } from 'firebase/auth'
import { connectFirestoreEmulator, getFirestore } from 'firebase/firestore/lite'
import { language } from './texts'

const { VITE_FIREBASE_API_KEY, VITE_FIREBASE_PROJECT_ID, VITE_FIREBASE_APP_ID } = import.meta.env

// Without the settings of the real project, only the local emulators can be reached: Firebase
// never lets a "demo-" project use real resources
export const isReal = Boolean(VITE_FIREBASE_API_KEY)
const app = initializeApp(
  isReal
    ? {
        apiKey: VITE_FIREBASE_API_KEY,
        projectId: VITE_FIREBASE_PROJECT_ID,
        appId: VITE_FIREBASE_APP_ID,
        authDomain: `${VITE_FIREBASE_PROJECT_ID}.firebaseapp.com`,
      }
    : { apiKey: 'demo', projectId: 'demo-rental-review' },
)

export const auth = getAuth(app)
auth.languageCode = language // Of the emails
export const db = getFirestore(app)

if (!isReal) {
  connectAuthEmulator(auth, 'http://127.0.0.1:9099', { disableWarnings: true })
  connectFirestoreEmulator(db, '127.0.0.1', 8080)
}
