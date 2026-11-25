import { Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { ArrowRight, BookOpen, Code2, Eye, Sparkles } from 'lucide-react'
import { modules, totalLessons } from '../data/curriculum'
import { lessonKey, useProgress } from '../lib/progress'
import { Icon } from '../components/layout/Icon'
import { HeroGraph } from '../components/visuals/HeroGraph'

export function HomePage() {
  const { isDone, count } = useProgress()
  return (
    <div className="grid-bg">
      <section className="mx-auto max-w-6xl px-6 pb-10 pt-14">
        <div className="grid items-center gap-10 lg:grid-cols-[1.1fr_1fr]">
          <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.5 }}>
            <span className="inline-flex items-center gap-2 rounded-full border border-indigo-500/30 bg-indigo-500/10 px-3 py-1 text-xs text-indigo-300"><Sparkles size={13} /> From first class to Netflix scale</span>
            <h1 className="mt-5 text-4xl font-bold leading-tight tracking-tight text-white md:text-5xl">
              Learn to <span className="bg-gradient-to-r from-indigo-400 via-violet-400 to-cyan-300 bg-clip-text text-transparent">think</span> like a system designer.
            </h1>
            <p className="mt-5 max-w-xl text-lg leading-relaxed text-slate-400">
              {totalLessons} lessons covering OOP, SOLID, concurrency, every common design pattern, 24 LLD machine coding problems, all HLD building blocks, 28 full system designs and the deep-dive questions interviewers love. Every lesson teaches <em className="text-slate-200">how to think</em>, shows it visually, and gives you runnable Java code.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link to="/m/start/thinking-framework" className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-indigo-500 to-violet-500 px-5 py-3 font-medium text-white shadow-lg shadow-indigo-500/25 transition hover:brightness-110">
                Start with the thinking framework <ArrowRight size={17} />
              </Link>
              <Link to="/m/start/roadmap" className="inline-flex items-center gap-2 rounded-xl border border-ink-600 bg-ink-900 px-5 py-3 font-medium text-slate-200 hover:border-indigo-500/50">See the 8 week roadmap</Link>
            </div>
            <div className="mt-8 flex flex-wrap gap-6 text-sm text-slate-400">
              <span className="flex items-center gap-2"><Eye size={16} className="text-cyan-300" /> Animated visuals</span>
              <span className="flex items-center gap-2"><Code2 size={16} className="text-violet-300" /> Runnable Java 17</span>
              <span className="flex items-center gap-2"><BookOpen size={16} className="text-emerald-300" /> Beginner to senior</span>
            </div>
          </motion.div>
          <HeroGraph />
        </div>
      </section>

      <section className="mx-auto max-w-6xl px-6 pb-20">
        <div className="mb-5 flex items-end justify-between">
          <h2 className="text-xl font-semibold text-white">The path</h2>
          <span className="text-sm text-slate-400">{count} of {totalLessons} lessons completed</span>
        </div>
        <div className="grid gap-4 md:grid-cols-2">
          {modules.map((m, i) => {
            const done = m.lessons.filter((l) => isDone(lessonKey(m.id, l.slug))).length
            const pct = Math.round((done / m.lessons.length) * 100)
            return (
              <motion.div key={m.id} initial={{ opacity: 0, y: 14 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true }} transition={{ delay: i * 0.04 }}>
                <Link to={`/m/${m.id}`} className="group relative block h-full overflow-hidden rounded-2xl border border-ink-700 bg-ink-900 p-5 transition hover:-translate-y-0.5 hover:border-indigo-500/40">
                  <div className={`absolute -right-10 -top-10 h-32 w-32 rounded-full bg-gradient-to-br ${m.color} opacity-10 blur-2xl transition group-hover:opacity-25`} />
                  <div className="flex items-start gap-4">
                    <span className={`grid h-11 w-11 shrink-0 place-items-center rounded-xl bg-gradient-to-br ${m.color} text-ink-950`}><Icon name={m.icon} size={20} /></span>
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2 text-xs text-slate-500">Step {i + 1} · {m.lessons.length} lessons</div>
                      <h3 className="mt-0.5 font-semibold text-slate-100">{m.title}</h3>
                      <p className="mt-1.5 text-sm leading-relaxed text-slate-400">{m.description}</p>
                      <div className="mt-4 h-1.5 overflow-hidden rounded-full bg-ink-800">
                        <div className={`h-full rounded-full bg-gradient-to-r ${m.color}`} style={{ width: `${pct}%` }} />
                      </div>
                    </div>
                  </div>
                </Link>
              </motion.div>
            )
          })}
        </div>
      </section>
    </div>
  )
}
