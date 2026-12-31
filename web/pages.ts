import { copyFileSync, readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import type { Plugin } from 'vite'

const SHARED_TITLE = 'Quem morou conta: leia esta avaliação de aluguel'

/**
 * GitHub Pages has no routes: it needs one file for each address that must answer 200, and opens
 * 404.html, with status 404, for the others. The apps that show a preview of a link do not run the
 * site, so what they show is written in the file; `/review?id=` is the address of the share button.
 */
export function pages(): Plugin {
  return {
    name: 'pages',
    apply: 'build',
    writeBundle({ dir }) {
      const index = join(dir!, 'index.html')
      for (const page of ['404', 'search', 'login', 'signup']) copyFileSync(index, join(dir!, `${page}.html`))
      const html = readFileSync(index, 'utf8')
      const shared = html.replace(/(property="og:title" content=")[^"]*/, `$1${SHARED_TITLE}`)
      if (shared === html) throw new Error('index.html has no og:title')
      writeFileSync(join(dir!, 'review.html'), shared)
    },
  }
}
