import { useEffect, useRef, useState, type ComponentType } from 'react'
import { Link, useParams } from 'react-router-dom'
import { motion, useScroll, useSpring } from 'framer-motion'
import { MDXProvider } from '@mdx-js/react'
import { ArrowLeft, ArrowRight, CheckCircle2, ChevronsDownUp, ChevronsUpDown, Circle, Clock } from 'lucide-react'
import { findLesson, modules } from '../data/curriculum'
import { lessonLoader } from '../lib/content'
import { lessonKey, useProgress } from '../lib/progress'
import { mdxComponents, ExpandContext } from '../components/mdx'
import { LevelBadge } from '../components/layout/LevelBadge'
import { Toc } from '../components/layout/Toc'
import { ErrorBoundary } from '../components/layout/ErrorBoundary'

export function LessonPage() {
  const { moduleId = '', slug = '' } = useParams()
  const { lesson, prev, next } = findLesson(moduleId, slug)
  const mod = modules.find((m) => m.id === moduleId)
  const [Content, setContent] = useState<ComponentType | null>(null)
  const [missing, setMissing] = useState(false)
  const [expand, setExpand] = useState<{ all: boolean; v: number }>({ all: false, v: 0 })
  const { isDone, toggle } = useProgress()
  const articleRef = useRef<HTMLElement>(null)
  const { scrollYProgress } = useScroll()
  const bar = useSpring(scrollYProgress, { stiffness: 120, damping: 30 })

  useEffect(() => {
    setContent(null); setMissing(false); setExpand({ all: false, v: 0 })
    const loader = lessonLoader(moduleId, slug)
    if (!loader) { setMissing(true); return }
    let live = true
    loader().then((m) => { if (live) setContent(() => m.default) })
    return () => { live = false }
  }, [moduleId, slug])

  if (!lesson || !mod) return <div className="p-10 text-slate-400">Lesson not found. <Link className="text-indigo-300" to="/">Go home</Link></div>
  const key = lessonKey(moduleId, slug)
  const done = isDone(key)

  return (
    <ExpandContext.Provider value={expand}>
      <motion.div className="fixed left-0 right-0 top-14 z-30 h-0.5 origin-left bg-gradient-to-r from-indigo-500 via-violet-500 to-cyan-400" style={{ scaleX: bar }} />
      <div className="mx-auto flex max-w-[1360px] gap-10 px-5 py-10 md:px-8">
        <article ref={articleRef} className="min-w-0 max-w-[56rem] flex-1">
          <nav className="mb-5 flex items-center gap-2 text-xs text-slate-500">
            <Link to="/" className="hover:text-slate-300">Home</Link><span>/</span>
            <Link to={`/m/${mod.id}`} className="hover:text-slate-300">{mod.title}</Link>
          </nav>
          <motion.header key={key} initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }}>
            <h1 className="text-3xl font-bold leading-tight tracking-tight text-white md:text-4xl">{lesson.title}</h1>
            <p className="mt-3 text-lg leading-relaxed text-slate-400">{lesson.summary}</p>
            <div className="mt-4 flex flex-wrap items-center gap-3 text-sm">
              <LevelBadge level={lesson.level} />
              <span className="flex items-center gap-1 text-slate-500"><Clock size={14} /> {lesson.mins} min read</span>
              <span className="flex-1" />
              <button onClick={() => setExpand((e) => ({ all: !e.all, v: e.v + 1 }))} className="flex items-center gap-1.5 rounded-lg border border-ink-700 px-3 py-1.5 text-xs text-slate-300 hover:border-indigo-500/50">
                {expand.all ? <ChevronsDownUp size={14} /> : <ChevronsUpDown size={14} />} {expand.all ? 'Collapse all' : 'Expand all'}
              </button>
              <button onClick={() => toggle(key)} className={`flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-medium ${done ? 'bg-emerald-500/15 text-emerald-300' : 'border border-ink-700 text-slate-300 hover:border-emerald-500/50'}`}>
                {done ? <CheckCircle2 size={14} /> : <Circle size={14} />} {done ? 'Completed' : 'Mark complete'}
              </button>
            </div>
          </motion.header>
          <div className="my-8 h-px bg-gradient-to-r from-ink-600 via-ink-700 to-transparent" />
          <MDXProvider components={mdxComponents}>
            <div className="lesson-body">
              {Content ? <ErrorBoundary resetKey={key}><Content /></ErrorBoundary> : missing ? <p className="text-slate-400">This lesson file is missing.</p> : <LoadingSkeleton />}
            </div>
          </MDXProvider>
          <div className="mt-14 flex flex-col items-center gap-4 rounded-2xl border border-ink-700 bg-ink-900 p-6 text-center">
            <p className="text-slate-300">Finished reading? Mark it done and keep the streak going.</p>
            <button onClick={() => toggle(key)} className={`flex items-center gap-2 rounded-xl px-5 py-2.5 font-medium ${done ? 'bg-emerald-500/15 text-emerald-300' : 'bg-gradient-to-r from-emerald-500 to-teal-500 text-white'}`}>
              {done ? <CheckCircle2 size={17} /> : <Circle size={17} />} {done ? 'Completed' : 'Mark as complete'}
            </button>
          </div>
          <div className="mt-6 grid gap-3 sm:grid-cols-2">
            {prev ? (
              <Link to={`/m/${prev.moduleId}/${prev.slug}`} className="group rounded-2xl border border-ink-700 bg-ink-900 p-4 hover:border-indigo-500/40">
                <span className="flex items-center gap-1 text-xs text-slate-500"><ArrowLeft size={13} /> Previous</span>
                <span className="mt-1 block font-medium text-slate-200 group-hover:text-indigo-200">{prev.title}</span>
              </Link>
            ) : <span />}
            {next && (
              <Link to={`/m/${next.moduleId}/${next.slug}`} className="group rounded-2xl border border-ink-700 bg-ink-900 p-4 text-right hover:border-indigo-500/40">
                <span className="flex items-center justify-end gap-1 text-xs text-slate-500">Next <ArrowRight size={13} /></span>
                <span className="mt-1 block font-medium text-slate-200 group-hover:text-indigo-200">{next.title}</span>
              </Link>
            )}
          </div>
        </article>
        <Toc deps={[Content]} />
      </div>
    </ExpandContext.Provider>
  )
}

function LoadingSkeleton() {
  return (
    <div className="space-y-3">
      {[90, 70, 95, 60, 80].map((w, i) => <div key={i} className="h-4 animate-pulse rounded bg-ink-800" style={{ width: `${w}%` }} />)}
    </div>
  )
}
