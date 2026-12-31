import { useState } from 'react'
import { Icon } from './components'
import { Dialog } from './Dialog'
import { Menu } from './Menu'
import { errorText, showMessage } from './messages'
import { block, REASONS, report, type ModerationTarget } from './moderation'
import { t } from './texts'

interface ModerationMenuProps {
  target: ModerationTarget
  userId: string
  onBlocked?: () => void
}

/** Report and block. Not to be used in what the user wrote. */
export function ModerationMenu({ target, userId, onBlocked }: ModerationMenuProps) {
  const [asking, setAsking] = useState<'report' | 'block'>()
  const [reason, setReason] = useState('')
  const isComment = target.comment !== undefined
  const close = () => {
    setAsking(undefined)
    setReason('')
  }
  const send = async (action: () => Promise<unknown>, message: string) => {
    try {
      await action()
      close()
      showMessage(t(message))
    } catch (error) {
      showMessage(t(errorText(error)))
    }
  }

  return (
    <>
      <Menu
        label={`${t(isComment ? 'comment_options' : 'review_options')}: ${target.authorName}`}
        icon={<span className="action"><Icon name="more" /></span>}
      >
        <button className="text" onClick={() => setAsking('report')}>
          {t(isComment ? 'report_comment' : 'report_review')}
        </button>
        {/* Old reviews may not say who wrote them */}
        {target.authorId && (
          <button className="text" onClick={() => setAsking('block')}>{t(isComment ? 'block_user' : 'block_author')}</button>
        )}
      </Menu>
      {asking === 'report' && (
        <Dialog
          title={t(isComment ? 'report_comment_title' : 'report_review_title')}
          action={t('send_report')}
          incomplete={!reason}
          onConfirm={() => send(() => report(userId, target, reason), 'report_sent')}
          onClose={close}
        >
          <fieldset className="reasons">
            <legend>{t('report_question')}</legend>
            {Object.entries(REASONS).map(([option, label]) => (
              <label key={option}>
                <input type="radio" name="reason" checked={reason === option} onChange={() => setReason(option)} />
                {t(label)}
              </label>
            ))}
          </fieldset>
        </Dialog>
      )}
      {asking === 'block' && (
        <Dialog
          title={isComment ? t('block_user_title', target.authorName) : t('block_author_title')}
          action={t('block')}
          danger
          onConfirm={() =>
            send(async () => {
              await block(userId, target)
              onBlocked?.()
            }, 'user_blocked')
          }
          onClose={close}
        >
          <p>{t('block_explanation')}</p>
        </Dialog>
      )}
    </>
  )
}
