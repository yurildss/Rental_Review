import appTexts from 'virtual:texts'
import { siteTexts } from './siteTexts'

export const CONTACT = 'habitold@zuhub.com.br'
export type Language = 'en' | 'pt'
const CHOICE = 'language'

function initialLanguage(): Language {
  const chosen = localStorage.getItem(CHOICE)
  if (chosen === 'en' || chosen === 'pt') return chosen
  return navigator.language.toLowerCase().startsWith('pt') ? 'pt' : 'en'
}

export const language: Language = initialLanguage()
document.documentElement.lang = language === 'pt' ? 'pt-BR' : 'en'

export function changeLanguage(chosen: Language) {
  localStorage.setItem(CHOICE, chosen)
  location.reload()
}

const texts: Record<string, string> = { ...appTexts.en, ...appTexts[language], ...siteTexts[language] }

/** `t('no_results', 'abc')` fills in the `%1$s` of the Android text. */
export function t(name: string, ...values: (string | number)[]): string {
  const text = texts[name]
  if (text === undefined) throw new Error(`There is no text called ${name}`)
  return text.replace(/%(\d)\$[sd]/g, (_, position) => String(values[position - 1]))
}

/** Page of the static site, in the language of the visitor. */
export const sitePage = (file: string) => `${language === 'pt' ? '/' : '/en/'}${file}`
