import { useEffect, useRef, type ReactNode } from 'react'

/** Button that opens a list of links and buttons. */
export function Menu({ label, icon, children }: { label: string; icon: ReactNode; children: ReactNode }) {
  const menu = useRef<HTMLDetailsElement>(null)
  // The browser only closes it with its own button
  useEffect(() => {
    const close = (event: Event) => {
      const target = event.target as Element
      const inside = menu.current?.contains(target) && !target.closest('.menuItems a, .menuItems button')
      if (menu.current && (event instanceof KeyboardEvent ? event.key === 'Escape' : !inside)) menu.current.open = false
    }
    document.addEventListener('click', close)
    document.addEventListener('keydown', close)
    return () => {
      document.removeEventListener('click', close)
      document.removeEventListener('keydown', close)
    }
  }, [])
  return (
    <details className="menu" ref={menu}>
      <summary aria-label={label}>{icon}</summary>
      <div className="menuItems">{children}</div>
    </details>
  )
}
