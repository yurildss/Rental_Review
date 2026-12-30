import { useId, useRef, useState, type KeyboardEvent } from 'react'
import { t } from './texts'

const SHOWN = 100 // Some states have hundreds of cities

/** Without accents or capitals, so that "sao paulo" finds "São Paulo". */
export const simplify = (text: string) => text.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().trim()

/** What starts with the text comes before what only contains it. */
export function findOptions(names: string[], typed: string): number[] {
  const wanted = simplify(typed)
  const starts: number[] = []
  const contains: number[] = []
  names.forEach((name, index) => {
    const at = simplify(name).indexOf(wanted)
    if (at >= 0) (at === 0 ? starts : contains).push(index)
  })
  return [...starts, ...contains]
}

interface ComboboxProps {
  label: string
  /** undefined while they cannot be chosen yet. */
  options?: string[]
  value: string
  onChange: (index: number) => void
  error?: string
}

/** List to choose from, by typing or not. */
export function Combobox({ label, options, value, onChange, error }: ComboboxProps) {
  const id = useId()
  const list = useRef<HTMLUListElement>(null)
  const [open, setOpen] = useState(false)
  const [typed, setTyped] = useState('')
  const [active, setActive] = useState(0)
  const matches = open && options ? findOptions(options, typed) : []

  const show = () => {
    if (open || !options) return
    setTyped('')
    setActive(Math.max(0, options.indexOf(value)))
    setOpen(true)
  }
  const choose = (index: number | undefined) => {
    setOpen(false)
    if (index !== undefined) onChange(index)
  }
  const move = (to: number) => {
    const next = Math.max(0, Math.min(to, matches.length - 1, SHOWN - 1))
    setActive(next)
    list.current?.children[next]?.scrollIntoView({ block: 'nearest' })
  }
  function onKeyDown(event: KeyboardEvent) {
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault()
      if (open) move(active + (event.key === 'ArrowDown' ? 1 : -1))
      else show()
    } else if (event.key === 'Enter' && open) {
      event.preventDefault()
      choose(matches[active])
    } else if (event.key === 'Escape' && open) {
      event.preventDefault()
      setOpen(false)
    }
  }

  return (
    <div className="field combobox">
      <label htmlFor={id}>{label}</label>
      <input
        id={id}
        role="combobox"
        autoComplete="off"
        aria-expanded={open}
        aria-controls={`${id}list`}
        aria-autocomplete="list"
        aria-activedescendant={open && matches.length ? `${id}${active}` : undefined}
        aria-invalid={Boolean(error)}
        aria-describedby={error && `${id}error`}
        disabled={!options}
        placeholder={open && value ? value : options && t('site_type_to_search')}
        value={open ? typed : value}
        onClick={show}
        onFocus={show}
        onKeyDown={onKeyDown}
        onChange={(event) => {
          setTyped(event.target.value)
          setActive(0)
          setOpen(true)
        }}
        onBlur={() => {
          // Typed in full, but not chosen in the list
          const exact = typed && options ? options.findIndex((name) => simplify(name) === simplify(typed)) : -1
          choose(exact < 0 ? undefined : exact)
        }}
      />
      {open && (
        <ul id={`${id}list`} ref={list} role="listbox" aria-label={label}>
          {matches.slice(0, SHOWN).map((option, position) => (
            <li
              key={option}
              id={`${id}${position}`}
              role="option"
              aria-selected={position === active}
              // Or the field would lose the focus and close the list before the click
              onPointerDown={(event) => event.preventDefault()}
              onMouseDown={(event) => event.preventDefault()}
              onClick={() => choose(option)}
            >
              {options![option]}
            </li>
          ))}
          {matches.length > SHOWN && <li role="presentation" className="hint">{t('site_type_for_more')}</li>}
          {!matches.length && <li role="presentation" className="hint">{t('no_results', typed)}</li>}
        </ul>
      )}
      <FieldError id={`${id}error`} error={error} />
    </div>
  )
}

export const FieldError = ({ id, error }: { id: string; error?: string }) =>
  error ? <p className="error" id={id}>{t(error)}</p> : null
