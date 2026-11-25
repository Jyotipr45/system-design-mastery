import { useEffect, useState } from 'react'
import { NavLink, useLocation } from 'react-router-dom'
import { AnimatePresence, motion } from 'framer-motion'
import { CheckCircle2, ChevronRight, Circle } from 'lucide-react'
import { modules } from '../../data/curriculum'
import { lessonKey, useProgress } from '../../lib/progress'
import { Icon } from './Icon'

export function Sidebar({ open, onClose }: { open: boolean; onClose: () => void }) {
  return (
    <>
      <AnimatePresence>
        {open && (
          <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} onClick={onClose}
            className="fixed inset-0 z-30 bg-black/60 lg:hidden" />
        )}
      </AnimatePresence>
      <aside className={`scroll-thin fixed bottom-0 top-14 z-30 w-72 overflow-y-auto border-r border-ink-700 bg-ink-950 px-3 py-4 transition-transform lg:translate-x-0 ${open ? 'translate-x-0' : '-translate-x-full'}`}>
        <nav className="space-y-1">
          {modules.map((m) => <ModuleGroup key={m.id} id={m.id} />)}
        </nav>
        <p className="mt-6 px-3 text-[11px] leading-relaxed text-slate-500">Progress is saved in this browser. Press Ctrl K to search.</p>
      </aside>
    </>
  )
}

function ModuleGroup({ id }: { id: string }) {
  const m = modules.find((x) => x.id === id)!
  const { pathname } = useLocation()
  const active = pathname === `/m/${id}` || pathname.startsWith(`/m/${id}/`)
  const [open, setOpen] = useState<boolean>(active)
  useEffect(() => { if (active) setOpen(true) }, [active])
  const { isDone } = useProgress()
  const done = m.lessons.filter((l) => isDone(lessonKey(m.id, l.slug))).length
  return (
    <div>
      <button onClick={() => setOpen((o) => !o)} className="group flex w-full items-center gap-2.5 rounded-lg px-2.5 py-2 text-left text-sm font-medium text-slate-200 hover:bg-ink-850">
        <span className={`grid h-7 w-7 place-items-center rounded-md bg-gradient-to-br ${m.color} text-ink-950`}><Icon name={m.icon} size={15} /></span>
        <span className="flex-1">{m.title}</span>
        <span className="text-[10px] text-slate-500">{done}/{m.lessons.length}</span>
        <motion.span animate={{ rotate: open ? 90 : 0 }}><ChevronRight size={14} className="text-slate-500" /></motion.span>
      </button>
      <AnimatePresence initial={false}>
        {open && (
          <motion.ul initial={{ height: 0, opacity: 0 }} animate={{ height: 'auto', opacity: 1 }} exit={{ height: 0, opacity: 0 }} className="ml-5 overflow-hidden border-l border-ink-700 pl-2">
            <li>
              <NavLink end to={`/m/${m.id}`} className={({ isActive }) => `block rounded-md px-2.5 py-1.5 text-[13px] ${isActive ? 'bg-indigo-500/15 text-indigo-300' : 'text-slate-400 hover:text-slate-200'}`}>Overview</NavLink>
            </li>
            {m.lessons.map((l) => {
              const k = lessonKey(m.id, l.slug)
              return (
                <li key={l.slug}>
                  <NavLink to={`/m/${m.id}/${l.slug}`} className={({ isActive }) => `flex items-start gap-2 rounded-md px-2.5 py-1.5 text-[13px] leading-snug ${isActive ? 'bg-indigo-500/15 text-indigo-200' : 'text-slate-400 hover:text-slate-200'}`}>
                    {isDone(k) ? <CheckCircle2 size={13} className="mt-0.5 shrink-0 text-emerald-400" /> : <Circle size={13} className="mt-0.5 shrink-0 text-slate-600" />}
                    <span>{l.title}</span>
                  </NavLink>
                </li>
              )
            })}
          </motion.ul>
        )}
      </AnimatePresence>
    </div>
  )
}
