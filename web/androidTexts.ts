import { readFileSync } from 'node:fs'
import type { Plugin } from 'vite'

const RES = new URL('../app/src/main/res/', import.meta.url)
const ENTITIES: Record<string, string> = { lt: '<', gt: '>', quot: '"', apos: "'", amp: '&' }

/** The texts of the Android app: `<string name="ok">OK</string>` becomes `{ ok: 'OK' }`. */
export function readTexts(folder: string): Record<string, string> {
  const xml = readFileSync(new URL(`${folder}/strings.xml`, RES), 'utf8')
  return Object.fromEntries(
    [...xml.matchAll(/<string name="(\w+)"[^>]*>([\s\S]*?)<\/string>/g)].map(([, name, text]) => [
      name,
      text
        .replace(/&(lt|gt|quot|apos|amp);/g, (_, entity) => ENTITIES[entity])
        .replace(/\\(.)/g, (_, char) => (char === 'n' ? '\n' : char)),
    ]),
  )
}

/** Serves both languages as `virtual:texts`, so that the app and the site never say different things. */
export function androidTexts(): Plugin {
  const id = '\0virtual:texts'
  return {
    name: 'android-texts',
    resolveId: (source) => (source === 'virtual:texts' ? id : undefined),
    load: (source) =>
      source === id
        ? `export default ${JSON.stringify({ en: readTexts('values'), pt: readTexts('values-pt') })}`
        : undefined,
  }
}
