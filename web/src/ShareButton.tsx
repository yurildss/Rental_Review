import { Icon } from './components'
import { showMessage } from './messages'
import type { Review } from './model'
import { isOpenToVisitors } from './reviews'
import { t } from './texts'

/** This address has a preview in WhatsApp and others, unlike `/review/<id>`: see `pages.ts`. */
const shareUrl = (id: string) => `${location.origin}/review?id=${encodeURIComponent(id)}`

/** Opens the share options of the phone; on computers, copies the link. */
export function ShareButton({ review, userId }: { review: Review; userId?: string }) {
  async function share() {
    const url = shareUrl(review.id)
    let done = ''
    try {
      // First of all: browsers only allow it right after the click
      if (navigator.share && matchMedia('(pointer: coarse)').matches) {
        await navigator.share({ title: review.title, text: t('site_share_text', review.title), url })
      } else {
        await navigator.clipboard.writeText(url)
        done = t('site_link_copied')
      }
    } catch (error) {
      if ((error as Error).name === 'AbortError') return // The person gave up
      return showMessage(t('site_link_not_copied', url))
    }
    // Visitors only see the open ones
    const open = !userId || (await isOpenToVisitors(review.id).catch(() => true))
    const message = [done, open ? '' : t('site_shared_closed')].filter(Boolean).join(' ')
    if (message) showMessage(message)
  }
  return (
    <button className="action" aria-label={`${t('site_share')}: ${review.title}`} onClick={share}>
      <Icon name="share" />
      {t('site_share')}
    </button>
  )
}
