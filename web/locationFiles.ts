import { readdirSync, readFileSync } from 'node:fs'
import type { Plugin } from 'vite'

const FOLDER = new URL('../app/src/main/assets/locations/', import.meta.url)

/** Serves the countries, states and cities of the Android app in `/locations`, with their license. */
export function locationFiles(): Plugin {
  const files = readdirSync(FOLDER)
  return {
    name: 'location-files',
    configureServer: (server) =>
      void server.middlewares.use('/locations', (request, response, next) => {
        const name = request.url?.slice(1) ?? ''
        if (!files.includes(name)) return next()
        response.setHeader('Content-Type', 'text/plain; charset=utf-8')
        response.end(readFileSync(new URL(name, FOLDER)))
      }),
    generateBundle() {
      for (const name of files) {
        this.emitFile({ type: 'asset', fileName: `locations/${name}`, source: readFileSync(new URL(name, FOLDER)) })
      }
    },
  }
}
