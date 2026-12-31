import { useEffect, useRef, useState, type FormEvent, type InputHTMLAttributes, type ReactNode } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { FieldError } from './Combobox'
import { EmptyState, Icon, Loading, usePageTitle } from './components'
import { emptyForm, errorsOf, toContent, toForm, type ReviewContent, type ReviewForm } from './form'
import { typeLabel } from './labels'
import { LocationFields } from './LocationFields'
import { errorText, showMessage } from './messages'
import { AIRBNB, PROPERTY_TYPES, type Review } from './model'
import { MAX_PHOTOS, shrinkPhoto, uploadPhoto } from './photos'
import { isOpenToVisitors, loadReview, publishReview, updateReview } from './reviews'
import { t } from './texts'

/** What was being written, to not lose it by leaving the page. */
let draft: { userId: string; form: ReviewForm } | undefined

export function NewReviewPage({ userId }: { userId: string }) {
  usePageTitle(t('rate_your_stay'))
  const navigate = useNavigate()
  const [kept, setKept] = useState(() => (draft?.userId === userId ? draft.form : undefined))
  return (
    <div className="page form">
      <h1>{t('rate_your_stay')}</h1>
      <p className="lead">{t('site_new_review_hint')}</p>
      {kept && (
        <p className="notice" role="status">
          {t('site_draft_kept')}
          <button
            className="text"
            onClick={() => {
              draft = undefined
              setKept(undefined)
            }}
          >
            {t('site_draft_discard')}
          </button>
        </p>
      )}
      <Form
        key={String(Boolean(kept))}
        initial={kept ?? emptyForm}
        action={t('publish_review')}
        onChange={(form) => void (draft = { userId, form })}
        onSave={async (content, openToVisitors) => {
          const id = await publishReview(content, userId, openToVisitors)
          draft = undefined
          showMessage(t('review_published'))
          navigate(`/review/${id}`, { replace: true })
        }}
      />
    </div>
  )
}

export function EditReviewPage({ userId }: { userId: string }) {
  usePageTitle(t('edit_review'))
  const id = useParams().id!
  const navigate = useNavigate()
  const [review, setReview] = useState<Review | null>()
  const [openToVisitors, setOpenToVisitors] = useState(false)
  const [error, setError] = useState('')
  useEffect(() => {
    let current = true
    Promise.all([loadReview(id), isOpenToVisitors(id)]).then(
      ([found, open]) => {
        if (!current) return
        setOpenToVisitors(open)
        setReview(found?.userId === userId ? found : null)
      },
      (failure) => current && setError(errorText(failure)),
    )
    return () => void (current = false)
  }, [id, userId])

  if (error) return <EmptyState title={t('site_load_failed')} hint={t(error)} />
  if (review === undefined) return <Loading />
  if (review === null) {
    return (
      <EmptyState title={t('review_not_available')} hint={t('review_deleted_edit')}>
        <Link className="button" to="/my-reviews">{t('my_reviews')}</Link>
      </EmptyState>
    )
  }
  return (
    <div className="page form">
      <h1>{t('edit_review')}</h1>
      <p className="lead">{review.title}</p>
      <Form
        initial={toForm(review, openToVisitors)}
        action={t('save_changes')}
        onSave={async (content, openToVisitors) => {
          await updateReview(id, content, openToVisitors)
          showMessage(t('review_updated'))
          navigate(`/review/${id}`, { replace: true })
        }}
      />
    </div>
  )
}

interface FormProps {
  initial: ReviewForm
  action: string
  onChange?: (form: ReviewForm) => void
  onSave: (content: ReviewContent, openToVisitors: boolean) => Promise<void>
}

function Form({ initial, action, onChange, onSave }: FormProps) {
  const [form, setForm] = useState(initial)
  const [checked, setChecked] = useState(false)
  const [saving, setSaving] = useState(false)
  const element = useRef<HTMLFormElement>(null)
  const errors = checked ? errorsOf(form) : {}
  const airbnb = form.platform === AIRBNB

  const change = (changes: Partial<ReviewForm>) => setForm((current) => ({ ...current, ...changes }))
  useEffect(() => {
    if (form === initial) return
    onChange?.(form)
    // Asks before closing the tab with something not saved
    const ask = (event: BeforeUnloadEvent) => event.preventDefault()
    window.addEventListener('beforeunload', ask)
    return () => window.removeEventListener('beforeunload', ask)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [form])

  async function submit(event: FormEvent) {
    event.preventDefault()
    setChecked(true)
    if (Object.keys(errorsOf(form)).length) {
      // After the messages are on the page
      requestAnimationFrame(() => {
        const wrong = element.current?.querySelector<HTMLElement>('[aria-invalid=true]')
        wrong?.scrollIntoView({ block: 'center' })
        if (wrong?.getAttribute('role') !== 'combobox') wrong?.focus({ preventScroll: true })
      })
      return
    }
    setSaving(true)
    try {
      let photos: string[]
      try {
        photos = await Promise.all(form.photos.map((photo) => (typeof photo === 'string' ? photo : uploadPhoto(photo))))
      } catch {
        showMessage(t('image_upload_failed'))
        return
      }
      await onSave(toContent(form, photos), form.openToVisitors)
    } catch {
      showMessage(t('review_save_failed'))
    } finally {
      setSaving(false)
    }
  }

  return (
    <form ref={element} onSubmit={submit} noValidate>
      <Section title={t('your_review')} hint={t('site_section_review')}>
        <RatingInput rating={form.rating} onChange={(rating) => change({ rating })} />
        <TextField
          name="title" label={t('title_label')} maxLength={200} error={errors.title}
          value={form.title} onChange={(event) => change({ title: event.target.value })}
        />
        <label className="field">
          {t(airbnb ? 'airbnb_review_label' : 'rental_review_label')}
          <textarea rows={6} maxLength={10000} value={form.review} onChange={(event) => change({ review: event.target.value })} />
        </label>
      </Section>
      <Section title={t('photos')} hint={t('site_section_photos')}>
        <PhotoInput photos={form.photos} onChange={(update) => setForm((current) => ({ ...current, photos: update(current.photos) }))} />
      </Section>
      <Section title={t('property')} hint={t(airbnb ? 'listing_explanation' : 'site_section_property')}>
        <Choices
          name="platform" label={t('property')} value={form.platform} onChange={(platform) => change({ platform })}
          options={[['', t('regular_rental')], [AIRBNB, t('airbnb_stay')]]}
        />
        <Choices
          name="type" label={t('property_type')} visibleLabel value={form.type} onChange={(type) => change({ type })}
          options={PROPERTY_TYPES.map((type) => [type, typeLabel(type)])} error={errors.type}
        />
        <div className="three">
          <LocationFields value={form} onChange={({ country, state, city }) => change({ country, state, city })} errors={errors} />
        </div>
        {airbnb ? (
          <TextField
            name="listing" label={t('listing_link')} inputMode="url" error={errors.listingUrl} maxLength={2000}
            value={form.listingUrl} onChange={(event) => change({ listingUrl: event.target.value })}
          />
        ) : (
          <div className="street-number">
            <TextField
              name="street" label={t('street')} maxLength={200}
              value={form.street} onChange={(event) => change({ street: event.target.value })}
            />
            <TextField
              name="number" label={t('number')} maxLength={30}
              value={form.number} onChange={(event) => change({ number: event.target.value })}
            />
          </div>
        )}
      </Section>
      <Section title={t('rental_period')} hint={t('site_section_period')}>
        <div className="two">
          <TextField
            name="start" label={t('site_start_date')} type="date" error={errors.startDate}
            value={form.startDate} onChange={(event) => change({ startDate: event.target.value })}
          />
          <TextField
            name="end" label={t('site_end_date')} type="date" min={form.startDate || undefined} error={errors.endDate}
            value={form.endDate} onChange={(event) => change({ endDate: event.target.value })}
          />
        </div>
      </Section>
      <Section title={t('who_can_read')} hint={t('open_to_visitors_hint')}>
        <label className="switch">
          <input
            type="checkbox" role="switch" checked={form.openToVisitors}
            onChange={(event) => change({ openToVisitors: event.target.checked })}
          />
          {t('open_to_visitors')}
        </label>
      </Section>
      <div className="submit">
        <button className="button" disabled={saving}>
          {saving ? <span className="spinner" role="img" aria-label={t('site_loading')} /> : action}
        </button>
      </div>
    </form>
  )
}

const Section = ({ title, hint, children }: { title: string; hint: string; children: ReactNode }) => (
  <section>
    <div>
      <h2>{title}</h2>
      <p className="hint">{hint}</p>
    </div>
    <div className="fields">{children}</div>
  </section>
)

type TextFieldProps = InputHTMLAttributes<HTMLInputElement> & { name: string; label: string; error?: string }
const TextField = ({ label, error, ...input }: TextFieldProps) => (
  <div className="field">
    <label htmlFor={input.name}>{label}</label>
    <input {...input} id={input.name} aria-invalid={Boolean(error)} aria-describedby={error && `${input.name}Error`} />
    <FieldError id={`${input.name}Error`} error={error} />
  </div>
)

const RatingInput = ({ rating, onChange }: { rating: number; onChange: (rating: number) => void }) => (
  <fieldset className="ratingInput">
    <legend>{t('site_rating')}</legend>
    {[1, 2, 3, 4, 5].map((star) => (
      <label key={star} className={star <= rating ? 'on' : undefined}>
        <input
          type="radio" name="rating" checked={star === rating} aria-label={t('rate_out_of', star)}
          onChange={() => onChange(star)}
        />
        <Icon name="star" />
      </label>
    ))}
  </fieldset>
)

interface ChoicesProps {
  name: string
  label: string
  visibleLabel?: boolean
  value: string
  options: string[][]
  onChange: (value: string) => void
  error?: string
}
const Choices = ({ name, label, visibleLabel, value, options, onChange, error }: ChoicesProps) => (
  <fieldset className="choices" aria-describedby={error && `${name}Error`}>
    <legend className={visibleLabel ? undefined : 'hidden'}>{label}</legend>
    {options.map(([option, text], index) => (
      <label key={option}>
        <input
          type="radio" name={name} checked={option === value} aria-invalid={index === 0 && Boolean(error)}
          onChange={() => onChange(option)}
        />
        {text}
      </label>
    ))}
    <FieldError id={`${name}Error`} error={error} />
  </fieldset>
)

type Photos = ReviewForm['photos']
function PhotoInput({ photos, onChange }: { photos: Photos; onChange: (update: (photos: Photos) => Photos) => void }) {
  const [dragging, setDragging] = useState(false)
  const [opening, setOpening] = useState(false)

  async function add(files: File[]) {
    const room = MAX_PHOTOS - photos.length
    if (files.length > room) showMessage(t('site_too_many_photos', MAX_PHOTOS))
    setOpening(true)
    // One at a time: photos of a phone take a lot of memory
    for (const file of files.slice(0, room)) {
      try {
        const photo = await shrinkPhoto(file)
        onChange((current) => (current.length < MAX_PHOTOS ? [...current, photo] : current))
      } catch {
        showMessage(t('site_photo_not_opened', file.name))
      }
    }
    setOpening(false)
  }

  return (
    <>
      {photos.length > 0 && (
        <ul className="previews">
          {photos.map((photo, index) => (
            <li key={index}>
              <Preview photo={photo} label={t('photo_number', index + 1)} />
              <button
                type="button"
                aria-label={t('remove_photo', index + 1)}
                onClick={() => onChange((current) => current.filter((other) => other !== photo))}
              >
                <Icon name="close" />
              </button>
            </li>
          ))}
        </ul>
      )}
      {photos.length < MAX_PHOTOS && (
        <label
          className={dragging ? 'drop over' : 'drop'}
          onDragOver={(event) => {
            event.preventDefault()
            setDragging(true)
          }}
          onDragLeave={() => setDragging(false)}
          onDrop={(event) => {
            event.preventDefault()
            setDragging(false)
            if (!opening) add([...event.dataTransfer.files])
          }}
        >
          <input
            type="file" accept="image/*" multiple aria-label={t('add_photos')} disabled={opening}
            onChange={(event) => {
              add([...(event.target.files ?? [])])
              event.target.value = '' // The same file can be chosen again
            }}
          />
          {opening ? <span className="spinner" role="img" aria-label={t('site_loading')} /> : <Icon name="photos" />}
          <span className="dragHint">{t('site_drop_photos')} <u>{t('site_choose_photos')}</u></span>
          <span className="touchHint">{t('add_photos')}</span>
        </label>
      )}
    </>
  )
}

function Preview({ photo, label }: { photo: string | Blob; label: string }) {
  const [url, setUrl] = useState(typeof photo === 'string' ? photo : undefined)
  useEffect(() => {
    if (typeof photo === 'string') return setUrl(photo)
    const address = URL.createObjectURL(photo)
    setUrl(address)
    return () => URL.revokeObjectURL(address)
  }, [photo])
  return <img src={url} alt={label} />
}
