import { useEffect, useState } from 'react'

interface Item { id: string; text: string; depth: number }

export function Toc({ deps }: { deps: unknown[] }) {
  const [items, setItems] = useState<Item[]>([])
  const [active, setActive] = useState('')
  useEffect(() => {
    const t = setTimeout(() => {
      const hs = Array.from(document.querySelectorAll<HTMLElement>('.lesson-body h2[id], .lesson-body h3[id]'))
      setItems(hs.map((h) => ({ id: h.id, text: h.textContent || '', depth: h.tagName === 'H2' ? 2 : 3 })))
      const obs = new IntersectionObserver((entries) => {
        for (const e of entries) if (e.isIntersecting) setActive(e.target.id)
      }, { rootMargin: '-80px 0px -70% 0px' })
      hs.forEach((h) => obs.observe(h))
      ;(window as unknown as { __tocObs?: IntersectionObserver }).__tocObs?.disconnect()
      ;(window as unknown as { __tocObs?: IntersectionObserver }).__tocObs = obs
    }, 120)
    return () => clearTimeout(t)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps)
  if (!items.length) return <aside className="hidden w-56 shrink-0 xl:block" />
  return (
    <aside className="hidden w-56 shrink-0 xl:block">
      <div className="scroll-thin sticky top-24 max-h-[calc(100vh-8rem)] overflow-y-auto">
        <p className="mb-3 text-xs font-semibold uppercase tracking-wider text-slate-500">On this page</p>
        <ul className="space-y-1 border-l border-ink-700">
          {items.map((it) => (
            <li key={it.id}>
              <a href={`#${it.id}`} onClick={(e) => { e.preventDefault(); document.getElementById(it.id)?.scrollIntoView({ behavior: 'smooth', block: 'start' }) }}
                className={`-ml-px block border-l py-1 text-[13px] leading-snug transition ${it.depth === 3 ? 'pl-6' : 'pl-3'} ${active === it.id ? 'border-indigo-400 text-indigo-200' : 'border-transparent text-slate-500 hover:text-slate-300'}`}>
                {it.text}
              </a>
            </li>
          ))}
        </ul>
      </div>
    </aside>
  )
}
