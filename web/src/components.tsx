import { useEffect, useLayoutEffect, useRef, useState, type ReactNode } from 'react'
import { addressText, typeLabel } from './labels'
import type { Address } from './model'
import { t } from './texts'

export function usePageTitle(title?: string) {
  useEffect(() => {
    document.title = title ? `${title} · ${t('app_name')}` : t('app_name')
  }, [title])
}

// Material icons, as in the app
const ICONS = {
  star: 'M12 17.27 18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z',
  place:
    'M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5a2.5 2.5 0 0 1 0-5 2.5 2.5 0 0 1 0 5z',
  date: 'M9 11H7v2h2v-2zm4 0h-2v2h2v-2zm4 0h-2v2h2v-2zm2-7h-1V2h-2v2H8V2H6v2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2zm0 16H5V9h14v11z',
  like: 'M1 21h4V9H1v12zm22-11a2 2 0 0 0-2-2h-6.31l.95-4.57.03-.32c0-.41-.17-.79-.44-1.06L14.17 1 7.59 7.59A2 2 0 0 0 7 9v10a2 2 0 0 0 2 2h9c.83 0 1.54-.5 1.84-1.22l3.02-7.05c.09-.23.14-.47.14-.73v-2z',
  comment: 'M20 2H4a2 2 0 0 0-2 2v18l4-4h14a2 2 0 0 0 2-2V4a2 2 0 0 0-2-2zm0 14H6l-2 2V4h16v12z',
  person: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z',
  back: 'M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z',
  search:
    'M15.5 14h-.79l-.28-.27A6.47 6.47 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0a4.5 4.5 0 1 1 0-9 4.5 4.5 0 0 1 0 9z',
  edit: 'M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z',
  home: 'M12 5.69l5 4.5V18h-2v-6H9v6H7v-7.81l5-4.5M12 3 2 12h3v8h6v-6h2v6h6v-8h3L12 3z',
  photos: 'M22 16V4a2 2 0 0 0-2-2H8a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2zm-11-4 2.03 2.71L16 11l4 5H8l3-4zM2 6v14a2 2 0 0 0 2 2h14v-2H4V6H2z',
  close: 'M19 6.41 17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z',
  previous: 'M15.41 7.41 14 6l-6 6 6 6 1.41-1.41L10.83 12z',
  next: 'M10 6 8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z',
}

/** Without a label it is only decoration, next to a text that says the same. */
export const Icon = ({ name, label }: { name: keyof typeof ICONS; label?: string }) => (
  <svg className="icon" viewBox="0 0 24 24" role={label ? 'img' : undefined} aria-label={label} aria-hidden={!label}>
    <path d={ICONS[name]} />
  </svg>
)

export const Loading = () => (
  <div className="loading" role="status" aria-label={t('site_loading')}>
    <span className="spinner" />
  </div>
)

interface EmptyStateProps {
  title: string
  hint: string
  children?: ReactNode
}
export const EmptyState = ({ title, hint, children }: EmptyStateProps) => (
  <div className="empty">
    <span className="badge"><Icon name="home" /></span>
    <h1>{title}</h1>
    <p>{hint}</p>
    {children}
  </div>
)

export const Avatar = ({ name }: { name: string }) => (
  <span className="avatar" aria-hidden="true">
    {name.trim() ? name.trim().split(/\s+/).slice(0, 2).map((word) => [...word][0].toUpperCase()).join('') : <Icon name="person" />}
  </span>
)

export const RatingStars = ({ rating }: { rating: number }) => (
  <span className="stars" role="img" aria-label={t('rated_out_of', rating)}>
    {[1, 2, 3, 4, 5].map((star) => (
      <span key={star} className={star <= rating ? 'on' : undefined}>
        <Icon name="star" />
      </span>
    ))}
  </span>
)

/** Where it was booked, when not a regular rental, and the property type. */
export const Tags = ({ platform, type }: { platform: string; type: string }) => (
  <span className="tags">
    {[platform, typeLabel(type)].filter(Boolean).map((tag) => (
      <span key={tag}>{tag}</span>
    ))}
  </span>
)

export function AddressLine({ address }: { address: Address }) {
  const text = addressText(address)
  return text ? (
    <p className="line">
      <Icon name="place" />
      <span>{text}</span>
    </p>
  ) : null
}

/** Photos to swipe on a phone, or to change with the buttons and the keyboard. */
export function Photos({ urls, onClick, first = 0 }: { urls: string[]; onClick?: () => void; first?: number }) {
  const strip = useRef<HTMLDivElement>(null)
  const [current, setCurrent] = useState(first)
  useLayoutEffect(() => {
    if (strip.current) strip.current.scrollLeft = first * strip.current.clientWidth
  }, [first])
  if (!urls.length) {
    return (
      <div className="photos none">
        <Icon name="home" />
        {t('no_photos')}
      </div>
    )
  }
  const show = (index: number) => {
    const element = strip.current!
    element.scrollTo({ left: index * element.clientWidth, behavior: 'smooth' })
  }
  return (
    <div className="photos">
      <div
        className="strip"
        ref={strip}
        onClick={onClick}
        onScroll={({ currentTarget: { scrollLeft, clientWidth } }) => setCurrent(Math.round(scrollLeft / clientWidth))}
      >
        {urls.map((url, index) => (
          <img key={index} src={url} alt={t('property_photo', index + 1, urls.length)} loading="lazy" />
        ))}
      </div>
      {urls.length > 1 && (
        <>
          <button
            className="previous"
            aria-label={t('site_previous_photo')}
            disabled={current === 0}
            onClick={() => show(current - 1)}
          >
            <Icon name="previous" />
          </button>
          <button
            className="next"
            aria-label={t('site_next_photo')}
            disabled={current === urls.length - 1}
            onClick={() => show(current + 1)}
          >
            <Icon name="next" />
          </button>
          <span className="counter">
            {current + 1}/{urls.length}
          </span>
        </>
      )}
    </div>
  )
}
