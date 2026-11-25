import { Link, useParams } from 'react-router-dom'
import { motion } from 'framer-motion'
import { CheckCircle2, Clock } from 'lucide-react'
import { modules } from '../data/curriculum'
import { lessonKey, useProgress } from '../lib/progress'
import { Icon } from '../components/layout/Icon'
import { LevelBadge } from '../components/layout/LevelBadge'

export function ModulePage() {
  const { moduleId } = useParams()
  const m = modules.find((x) => x.id === moduleId) ?? modules[0]
  const { isDone } = useProgress()
  const mins = m.lessons.reduce((a, l) => a + l.mins, 0)
  return (
    <div className="mx-auto max-w-5xl px-6 py-10">
      <div className="relative overflow-hidden rounded-3xl border border-ink-700 bg-ink-900 p-8">
        <div className={`absolute -right-16 -top-16 h-56 w-56 rounded-full bg-gradient-to-br ${m.color} opacity-20 blur-3xl`} />
        <span className={`grid h-12 w-12 place-items-center rounded-xl bg-gradient-to-br ${m.color} text-ink-950`}><Icon name={m.icon} size={22} /></span>
        <h1 className="mt-4 text-3xl font-bold text-white">{m.title}</h1>
        <p className="mt-2 max-w-2xl text-slate-400">{m.description}</p>
        <p className="mt-4 text-sm text-slate-500">{m.lessons.length} lessons · about {Math.round(mins / 60)} hours of reading, plus practice</p>
      </div>
      <ol className="mt-8 space-y-3">
        {m.lessons.map((l, i) => (
          <motion.li key={l.slug} initial={{ opacity: 0, x: -10 }} animate={{ opacity: 1, x: 0 }} transition={{ delay: Math.min(i * 0.025, 0.5) }}>
            <Link to={`/m/${m.id}/${l.slug}`} className="group flex items-start gap-4 rounded-2xl border border-ink-700 bg-ink-900 p-4 transition hover:border-indigo-500/40">
              <span className="grid h-9 w-9 shrink-0 place-items-center rounded-lg bg-ink-800 text-sm font-semibold text-slate-300">
                {isDone(lessonKey(m.id, l.slug)) ? <CheckCircle2 size={18} className="text-emerald-400" /> : i + 1}
              </span>
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="font-medium text-slate-100 group-hover:text-indigo-200">{l.title}</span>
                  <LevelBadge level={l.level} />
                  <span className="flex items-center gap-1 text-xs text-slate-500"><Clock size={12} /> {l.mins} min</span>
                </div>
                <p className="mt-1 text-sm text-slate-400">{l.summary}</p>
              </div>
            </Link>
          </motion.li>
        ))}
      </ol>
    </div>
  )
}
