import { Children, createContext, isValidElement, useContext, useEffect, useState, type ReactNode } from 'react'
import { AnimatePresence, motion } from 'framer-motion'
import { AlertTriangle, Brain, ChevronDown, Lightbulb, MessageCircleQuestion, Sparkles, Target, Baby, Info, CheckCircle2, XCircle, Rocket } from 'lucide-react'

export const ExpandContext = createContext<{ all: boolean; v: number }>({ all: false, v: 0 })

const calloutStyles = {
  think: { icon: Brain, cls: 'border-violet-500/40 bg-violet-500/[0.07]', title: 'How to think', ic: 'text-violet-300' },
  tip: { icon: Lightbulb, cls: 'border-emerald-500/40 bg-emerald-500/[0.07]', title: 'Tip', ic: 'text-emerald-300' },
  warn: { icon: AlertTriangle, cls: 'border-amber-500/40 bg-amber-500/[0.07]', title: 'Watch out', ic: 'text-amber-300' },
  interview: { icon: Target, cls: 'border-rose-500/40 bg-rose-500/[0.07]', title: 'In the interview', ic: 'text-rose-300' },
  analogy: { icon: Baby, cls: 'border-cyan-500/40 bg-cyan-500/[0.07]', title: 'Real life analogy', ic: 'text-cyan-300' },
  info: { icon: Info, cls: 'border-sky-500/40 bg-sky-500/[0.07]', title: 'Note', ic: 'text-sky-300' },
  tldr: { icon: Sparkles, cls: 'border-indigo-500/40 bg-gradient-to-br from-indigo-500/[0.12] to-cyan-500/[0.05]', title: 'TL;DR', ic: 'text-indigo-300' },
  senior: { icon: Rocket, cls: 'border-fuchsia-500/40 bg-fuchsia-500/[0.07]', title: 'Senior level insight', ic: 'text-fuchsia-300' },
} as const

export function Callout({ type = 'info', title, children }: { type?: keyof typeof calloutStyles; title?: string; children: ReactNode }) {
  const s = calloutStyles[type]
  const I = s.icon
  return (
    <motion.div initial={{ opacity: 0, y: 8 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true, margin: '-40px' }}
      className={`my-6 rounded-2xl border p-5 ${s.cls}`}>
      <div className={`mb-2 flex items-center gap-2 text-sm font-semibold ${s.ic}`}><I size={17} /> {title ?? s.title}</div>
      <div className="callout-body text-[15px] leading-relaxed text-slate-300 [&>*:first-child]:mt-0 [&>*:last-child]:mb-0">{children}</div>
    </motion.div>
  )
}

/** Expandable deep-dive section. Opens with the page level "Expand all" toggle too. */
export function Deep({ title, children, open: initial = false, level }: { title: string; children: ReactNode; open?: boolean; level?: string }) {
  const ctx = useContext(ExpandContext)
  const [open, setOpen] = useState(initial)
  useEffect(() => { if (ctx.v > 0) setOpen(ctx.all) }, [ctx])
  return (
    <div className="my-5 overflow-hidden rounded-2xl border border-ink-700 bg-ink-900">
      <button onClick={() => setOpen((o) => !o)} className="flex w-full items-center gap-3 px-5 py-4 text-left hover:bg-ink-850">
        <span className="grid h-7 w-7 place-items-center rounded-lg bg-indigo-500/15 text-indigo-300"><Sparkles size={14} /></span>
        <span className="flex-1 font-medium text-slate-100">{title}</span>
        {level && <span className="rounded-full bg-ink-800 px-2 py-0.5 text-[10px] text-slate-400">{level}</span>}
        <motion.span animate={{ rotate: open ? 180 : 0 }}><ChevronDown size={18} className="text-slate-500" /></motion.span>
      </button>
      <AnimatePresence initial={false}>
        {open && (
          <motion.div initial={{ height: 0, opacity: 0 }} animate={{ height: 'auto', opacity: 1 }} exit={{ height: 0, opacity: 0 }} transition={{ duration: 0.25 }}>
            <div className="border-t border-ink-700 px-5 pb-5 pt-1 [&>*:last-child]:mb-0">{children}</div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  )
}

export function Steps({ children }: { children: ReactNode }) {
  const items = Children.toArray(children).filter(isValidElement)
  return (
    <ol className="relative my-6 space-y-4 border-l-2 border-ink-700 pl-0">
      {items.map((c, i) => (
        <motion.li key={i} initial={{ opacity: 0, x: -10 }} whileInView={{ opacity: 1, x: 0 }} viewport={{ once: true }} transition={{ delay: i * 0.05 }} className="relative ml-6">
          <span className="absolute -left-[37px] grid h-7 w-7 place-items-center rounded-full border-2 border-ink-950 bg-gradient-to-br from-indigo-500 to-cyan-400 text-xs font-bold text-ink-950">{i + 1}</span>
          {c}
        </motion.li>
      ))}
    </ol>
  )
}

export function Step({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="rounded-xl border border-ink-700 bg-ink-900 p-4">
      <div className="font-semibold text-slate-100">{title}</div>
      {children && <div className="mt-1.5 text-[15px] leading-relaxed text-slate-400 [&>*:first-child]:mt-0 [&>*:last-child]:mb-0 [&_p]:my-2">{children}</div>}
    </div>
  )
}

export function QA({ q, children, level }: { q: string; children: ReactNode; level?: string }) {
  const ctx = useContext(ExpandContext)
  const [open, setOpen] = useState(false)
  useEffect(() => { if (ctx.v > 0) setOpen(ctx.all) }, [ctx])
  return (
    <div className="my-3 rounded-xl border border-ink-700 bg-ink-900">
      <button onClick={() => setOpen((o) => !o)} className="flex w-full items-start gap-3 px-4 py-3 text-left">
        <MessageCircleQuestion size={18} className="mt-0.5 shrink-0 text-rose-300" />
        <span className="flex-1 font-medium text-slate-200">{q}</span>
        {level && <span className="rounded-full bg-ink-800 px-2 py-0.5 text-[10px] text-slate-400">{level}</span>}
        <motion.span animate={{ rotate: open ? 180 : 0 }}><ChevronDown size={16} className="text-slate-500" /></motion.span>
      </button>
      <AnimatePresence initial={false}>
        {open && (
          <motion.div initial={{ height: 0 }} animate={{ height: 'auto' }} exit={{ height: 0 }} className="overflow-hidden">
            <div className="border-t border-ink-700 px-4 pb-4 pl-11 pt-1 text-[15px] [&>*:last-child]:mb-0">{children}</div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  )
}

export function Takeaways({ children }: { children: ReactNode }) {
  return (
    <div className="my-8 rounded-2xl border border-emerald-500/30 bg-gradient-to-br from-emerald-500/[0.08] to-transparent p-5">
      <div className="mb-2 flex items-center gap-2 font-semibold text-emerald-300"><CheckCircle2 size={18} /> Key takeaways</div>
      <div className="[&_li]:marker:text-emerald-400 [&>*:last-child]:mb-0">{children}</div>
    </div>
  )
}

export function Tabs({ labels, children }: { labels: string[]; children: ReactNode }) {
  const items = Children.toArray(children).filter(isValidElement)
  const [i, setI] = useState(0)
  return (
    <div className="my-6">
      <div className="flex flex-wrap gap-1 rounded-xl border border-ink-700 bg-ink-900 p-1">
        {labels.map((l, k) => (
          <button key={l} onClick={() => setI(k)} className={`relative rounded-lg px-3 py-1.5 text-sm ${k === i ? 'text-white' : 'text-slate-400 hover:text-slate-200'}`}>
            {k === i && <motion.span layoutId={`tab-${labels.join()}`} className="absolute inset-0 rounded-lg bg-indigo-500/25" />}
            <span className="relative">{l}</span>
          </button>
        ))}
      </div>
      <AnimatePresence mode="wait">
        <motion.div key={i} initial={{ opacity: 0, y: 6 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -6 }} transition={{ duration: 0.15 }}>
          {items[i]}
        </motion.div>
      </AnimatePresence>
    </div>
  )
}
export function Tab({ children }: { children: ReactNode }) { return <div>{children}</div> }

export function Compare({ children }: { children: ReactNode }) {
  return <div className="my-6 grid gap-4 md:grid-cols-2">{children}</div>
}
export function Side({ type, title, children }: { type: 'bad' | 'good' | 'neutral'; title: string; children: ReactNode }) {
  const st = type === 'bad' ? 'border-rose-500/40 bg-rose-500/[0.05]' : type === 'good' ? 'border-emerald-500/40 bg-emerald-500/[0.05]' : 'border-ink-600 bg-ink-900'
  const I = type === 'bad' ? XCircle : type === 'good' ? CheckCircle2 : Info
  const ic = type === 'bad' ? 'text-rose-300' : type === 'good' ? 'text-emerald-300' : 'text-sky-300'
  return (
    <div className={`min-w-0 rounded-2xl border p-4 ${st}`}>
      <div className={`mb-2 flex items-center gap-2 font-semibold ${ic}`}><I size={17} /> {title}</div>
      <div className="text-[15px] [&>*:first-child]:mt-0 [&>*:last-child]:mb-0 [&_.code-surface]:my-3">{children}</div>
    </div>
  )
}

export function Cards({ children, cols = 2 }: { children: ReactNode; cols?: 2 | 3 }) {
  return <div className={`my-6 grid gap-3 sm:grid-cols-2 ${cols === 3 ? 'lg:grid-cols-3' : ''}`}>{children}</div>
}
export function Card({ title, icon, children }: { title: string; icon?: string; children: ReactNode }) {
  return (
    <motion.div whileHover={{ y: -3 }} className="rounded-2xl border border-ink-700 bg-ink-900 p-4">
      <div className="mb-1.5 font-semibold text-slate-100">{icon && <span className="mr-1.5">{icon}</span>}{title}</div>
      <div className="text-sm leading-relaxed text-slate-400 [&>*:first-child]:mt-0 [&>*:last-child]:mb-0 [&_p]:my-1.5">{children}</div>
    </motion.div>
  )
}

/** Big formula / number highlight */
export function Formula({ children, note }: { children: ReactNode; note?: string }) {
  return (
    <div className="my-6 rounded-2xl border border-indigo-500/30 bg-indigo-500/[0.06] p-5 text-center">
      <div className="font-mono text-lg text-indigo-100">{children}</div>
      {note && <div className="mt-2 text-sm text-slate-400">{note}</div>}
    </div>
  )
}
