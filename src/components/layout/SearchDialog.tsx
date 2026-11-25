import { useEffect, useMemo, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { AnimatePresence, motion } from 'framer-motion'
import { CornerDownLeft, Search } from 'lucide-react'
import { allLessons } from '../../data/curriculum'
import { LevelBadge } from './LevelBadge'

export function SearchDialog({ open, onClose }: { open: boolean; onClose: () => void }) {
  const [q, setQ] = useState('')
  const [sel, setSel] = useState(0)
  const nav = useNavigate()
  const input = useRef<HTMLInputElement>(null)

  useEffect(() => { if (open) { setQ(''); setSel(0); setTimeout(() => input.current?.focus(), 30) } }, [open])

  const results = useMemo(() => {
    const terms = q.toLowerCase().split(/\s+/).filter(Boolean)
    if (!terms.length) return allLessons.slice(0, 12)
    return allLessons
      .map((l) => {
        const hay = `${l.title} ${l.summary} ${(l.tags || []).join(' ')} ${l.moduleTitle}`.toLowerCase()
        let score = 0
        for (const t of terms) {
          if (!hay.includes(t)) return null
          score += l.title.toLowerCase().includes(t) ? 3 : 1
        }
        return { l, score }
      })
      .filter(Boolean)
      .sort((a, b) => b!.score - a!.score)
      .slice(0, 20)
      .map((x) => x!.l)
  }, [q])

  const go = (i: number) => { const r = results[i]; if (r) { nav(`/m/${r.moduleId}/${r.slug}`); onClose() } }

  return (
    <AnimatePresence>
      {open && (
        <motion.div className="fixed inset-0 z-50 flex items-start justify-center bg-black/60 p-4 pt-[12vh] backdrop-blur-sm" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={onClose}>
          <motion.div initial={{ y: -16, scale: 0.98 }} animate={{ y: 0, scale: 1 }} exit={{ y: -16, scale: 0.98 }} onClick={(e) => e.stopPropagation()}
            className="w-full max-w-2xl overflow-hidden rounded-2xl border border-ink-600 bg-ink-900 shadow-2xl shadow-indigo-950/40">
            <div className="flex items-center gap-3 border-b border-ink-700 px-4">
              <Search size={18} className="text-slate-500" />
              <input ref={input} value={q} onChange={(e) => { setQ(e.target.value); setSel(0) }}
                onKeyDown={(e) => {
                  if (e.key === 'ArrowDown') { e.preventDefault(); setSel((s) => Math.min(s + 1, results.length - 1)) }
                  if (e.key === 'ArrowUp') { e.preventDefault(); setSel((s) => Math.max(s - 1, 0)) }
                  if (e.key === 'Enter') go(sel)
                  if (e.key === 'Escape') onClose()
                }}
                placeholder="Search: kafka, singleton, parking lot, idempotency..." className="h-14 flex-1 bg-transparent text-slate-100 outline-none placeholder:text-slate-500" />
            </div>
            <ul className="scroll-thin max-h-[55vh] overflow-y-auto p-2">
              {results.map((l, i) => (
                <li key={l.moduleId + l.slug}>
                  <button onMouseEnter={() => setSel(i)} onClick={() => go(i)} className={`flex w-full items-start gap-3 rounded-xl px-3 py-2.5 text-left ${i === sel ? 'bg-indigo-500/15' : ''}`}>
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2"><span className="font-medium text-slate-100">{l.title}</span><LevelBadge level={l.level} /></div>
                      <div className="truncate text-xs text-slate-400">{l.moduleTitle} · {l.summary}</div>
                    </div>
                    {i === sel && <CornerDownLeft size={14} className="mt-1 text-slate-500" />}
                  </button>
                </li>
              ))}
              {!results.length && <li className="p-6 text-center text-sm text-slate-500">No lessons match "{q}"</li>}
            </ul>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  )
}
