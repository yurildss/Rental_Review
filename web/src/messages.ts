const listeners = new Set<(text: string) => void>()

/** Shows a short message at the bottom of the page, like the snackbar of the app. */
export const showMessage = (text: string) => listeners.forEach((listener) => listener(text))

export function onMessage(listener: (text: string) => void) {
  listeners.add(listener)
  return () => void listeners.delete(listener)
}

const ERRORS: Record<string, string> = {
  'auth/network-request-failed': 'network_error',
  unavailable: 'network_error',
  'auth/too-many-requests': 'too_many_requests_error',
  'auth/email-already-in-use': 'email_in_use_error',
  'auth/weak-password': 'password_error',
  'auth/invalid-email': 'email_error',
  'auth/invalid-credential': 'credentials_error',
  'auth/wrong-password': 'credentials_error',
  'auth/user-not-found': 'credentials_error',
  'auth/user-disabled': 'credentials_error',
}

/** Name of the text for an error: the messages of Firebase are technical and only in English. */
export function errorText(error: unknown): string {
  const code = (error as { code?: string } | null)?.code ?? ''
  return ERRORS[code] ?? (navigator.onLine === false ? 'network_error' : 'generic_error')
}
