import { useEffect, useMemo, useRef, useState } from 'react'
import { AnimatePresence, motion } from 'framer-motion'
import { Activity, Box, Clock, Cloud, Cog, Database, Globe, HardDrive, ListOrdered, Lock, Monitor, Pause, Play, RotateCcw, Search, Server, ShieldCheck, Signpost, Smartphone, SkipForward, Split, User, Zap, Bell, FileText, Cpu } from 'lucide-react'

const kinds = {
  client: { I: Monitor, c: '#818cf8' },
  mobile: { I: Smartphone, c: '#818cf8' },
  user: { I: User, c: '#818cf8' },
  lb: { I: Split, c: '#f472b6' },
  gateway: { I: ShieldCheck, c: '#f472b6' },
  server: { I: Server, c: '#38bdf8' },
  service: { I: Box, c: '#38bdf8' },
  worker: { I: Cog, c: '#2dd4bf' },
  db: { I: Database, c: '#fbbf24' },
  cache: { I: Zap, c: '#f87171' },
  queue: { I: ListOrdered, c: '#a78bfa' },
  stream: { I: Activity, c: '#a78bfa' },
  cdn: { I: Globe, c: '#34d399' },
  storage: { I: HardDrive, c: '#fb923c' },
  dns: { I: Signpost, c: '#34d399' },
  search: { I: Search, c: '#facc15' },
  external: { I: Cloud, c: '#94a3b8' },
  lock: { I: Lock, c: '#f87171' },
  timer: { I: Clock, c: '#2dd4bf' },
  notify: { I: Bell, c: '#f472b6' },
  log: { I: FileText, c: '#94a3b8' },
  cpu: { I: Cpu, c: '#38bdf8' },
} as const
export type NodeKind = keyof typeof kinds

export interface FlowNode { id: string; label: string; kind?: NodeKind; x: number; y: number; sub?: string }
export interface Scenario { name: string; steps: string[] }

interface Edge { a: string; b: string; label?: string; dashed?: boolean }
// edge syntax: "a-b", "a-b:label", "a~b:label" (dashed)
function parseEdge(s: string): Edge {
  const [pair, ...rest] = s.split(':')
  const dashed = pair.includes('~')
  const [a, b] = pair.split(/[-~]/).map((x) => x.trim())
  return { a, b, label: rest.join(':').trim() || undefined, dashed }
}
// step syntax: "a>b: text"  or "a>b>c: text" (multi hop) or "@node: text" (highlight only)
function parseStep(s: string) {
  const idx = s.indexOf(':')
  const head = (idx >= 0 ? s.slice(0, idx) : s).trim()
  const text = idx >= 0 ? s.slice(idx + 1).trim() : ''
  if (head.startsWith('@')) return { hops: [] as [string, string][], focus: head.slice(1).split(',').map((x) => x.trim()), text }
  const ids = head.split('>').map((x) => x.trim())
  const hops: [string, string][] = []
  for (let i = 0; i < ids.length - 1; i++) hops.push([ids[i], ids[i + 1]])
  return { hops, focus: [ids[ids.length - 1]], text }
}

const NW = 128, NH = 58
// width that fits the label (12.5px semibold ~7.3px/char) and sub text (10px ~5.6px/char) after the icon
const nodeW = (n: { label: string; sub?: string }) => Math.max(NW, Math.ceil(54 + Math.max(n.label.length * 7.3, (n.sub?.length ?? 0) * 5.6)))
const HOP = 0.75 // seconds per hop; multi-hop packets travel one hop after another
// Long chains get more reading time so the packet finishes before the next step starts.
const stepDuration = (hops: number) => Math.max(2600, hops * HOP * 1000 + 2000)

export function Flow({ nodes, edges = [], scenarios = [], title, height = 360, width = 1000, autoplay = false }: {
  nodes: FlowNode[]; edges?: string[]; scenarios?: Scenario[]; title?: string; height?: number; width?: number; autoplay?: boolean
}) {
  const E = useMemo(() => edges.map(parseEdge), [edges])
  const N = useMemo(() => Object.fromEntries(nodes.map((n) => [n.id, n])), [nodes])
  const [sc, setSc] = useState(0)
  const [step, setStep] = useState(-1)
  const [playing, setPlaying] = useState(autoplay)
  const steps = useMemo(() => (scenarios[sc]?.steps ?? []).map(parseStep), [scenarios, sc])
  const timer = useRef<number>()

  useEffect(() => {
    if (!playing) return
    timer.current = window.setTimeout(() => {
      setStep((s) => {
        if (s + 1 >= steps.length) { setPlaying(false); return s }
        return s + 1
      })
    }, step < 0 ? 200 : stepDuration(steps[step]?.hops.length ?? 0))
    return () => clearTimeout(timer.current)
  }, [playing, step, steps.length])

  // Grow the canvas so no node (or its focus ring) is ever cut off at an edge.
  const vb = useMemo(() => {
    const pad = 12
    let x0 = 0, y0 = 0, x1 = width, y1 = height
    for (const n of nodes) {
      const w = nodeW(n)
      x0 = Math.min(x0, n.x - w / 2 - pad); x1 = Math.max(x1, n.x + w / 2 + pad)
      y0 = Math.min(y0, n.y - NH / 2 - pad); y1 = Math.max(y1, n.y + NH / 2 + pad)
    }
    return { x: x0, y: y0, w: x1 - x0, h: y1 - y0 }
  }, [nodes, width, height])

  const cur = step >= 0 ? steps[step] : null
  const activeEdges = new Set((cur?.hops ?? []).flatMap(([a, b]) => [`${a}|${b}`, `${b}|${a}`]))
  const focus = new Set(cur?.focus ?? [])

  return (
    <figure className="code-surface my-6 overflow-hidden rounded-2xl border border-ink-700 bg-[#0a0e18]">
      {(title || scenarios.length > 0) && (
        <div className="flex flex-wrap items-center gap-2 border-b border-white/5 px-4 py-2">
          {title && <span className="mr-2 text-xs font-medium text-slate-400">{title}</span>}
          {scenarios.map((s, i) => (
            <button key={s.name} onClick={() => { setSc(i); setStep(-1); setPlaying(false) }}
              className={`rounded-full px-3 py-1 text-xs ${i === sc ? 'bg-indigo-500/25 text-indigo-100' : 'text-slate-400 hover:text-slate-200'}`}>{s.name}</button>
          ))}
        </div>
      )}
      <div className="scroll-thin overflow-x-auto">
        <svg viewBox={`${vb.x} ${vb.y} ${vb.w} ${vb.h}`} className="block w-full" style={{ minWidth: 620 }}>
          <defs>
            <marker id="fl-arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse">
              <path d="M0,0 L10,5 L0,10 z" fill="#475569" />
            </marker>
            <radialGradient id="pkt"><stop offset="0" stopColor="#fff" /><stop offset="0.4" stopColor="#a5b4fc" /><stop offset="1" stopColor="#6366f1" stopOpacity="0" /></radialGradient>
          </defs>
          {E.map((e, i) => {
            const a = N[e.a], b = N[e.b]
            if (!a || !b) return null
            const on = activeEdges.has(`${e.a}|${e.b}`)
            const mx = (a.x + b.x) / 2, my = (a.y + b.y) / 2
            return (
              <g key={i}>
                <line x1={a.x} y1={a.y} x2={b.x} y2={b.y} stroke={on ? '#818cf8' : '#2a3550'} strokeWidth={on ? 2.5 : 1.6} strokeDasharray={e.dashed ? '6 5' : undefined} />
                {!cur && <line x1={a.x} y1={a.y} x2={b.x} y2={b.y} stroke="#6366f1" strokeOpacity={0.35} strokeWidth={1.6} strokeDasharray="4 16" className="animate-dash" />}
                {e.label && (
                  <g>
                    <rect x={mx - e.label.length * 3.3 - 6} y={my - 10} width={e.label.length * 6.6 + 12} height={19} rx={6} fill="#0a0e18" stroke="#1c2539" />
                    <text x={mx} y={my + 4} textAnchor="middle" fontSize={11} fill={on ? '#c7d2fe' : '#94a3b8'} fontFamily="Inter Variable, sans-serif">{e.label}</text>
                  </g>
                )}
              </g>
            )
          })}
          {nodes.map((n) => {
            const k = kinds[n.kind ?? 'service']
            const f = focus.has(n.id)
            const w = nodeW(n)
            return (
              <g key={n.id}>
                <motion.rect x={n.x - w / 2} y={n.y - NH / 2} width={w} height={NH} rx={14} fill="#111827"
                  animate={{ stroke: f ? k.c : '#2a3550', strokeWidth: f ? 2.5 : 1.4 }} />
                {f && <motion.rect x={n.x - w / 2 - 5} y={n.y - NH / 2 - 5} width={w + 10} height={NH + 10} rx={18} fill="none" stroke={k.c}
                  initial={{ opacity: 0.8 }} animate={{ opacity: 0 }} transition={{ duration: 1.2, repeat: Infinity }} />}
                <k.I x={n.x - w / 2 + 12} y={n.y - 11} width={22} height={22} color={k.c} strokeWidth={1.8} />
                <text x={n.x - w / 2 + 42} y={n.y + (n.sub ? -2 : 4)} fontSize={12.5} fontWeight={600} fill="#e2e8f0" fontFamily="Inter Variable, sans-serif">{n.label}</text>
                {n.sub && <text x={n.x - w / 2 + 42} y={n.y + 13} fontSize={10} fill="#64748b" fontFamily="Inter Variable, sans-serif">{n.sub}</text>}
              </g>
            )
          })}
          <AnimatePresence>
            {cur?.hops.map(([a, b], i) => {
              const A = N[a], B = N[b]
              if (!A || !B) return null
              return (
                <motion.circle key={`${sc}-${step}-${i}`} r={9} fill="url(#pkt)"
                  initial={{ cx: A.x, cy: A.y, opacity: 0 }}
                  animate={{ cx: [A.x, B.x], cy: [A.y, B.y], opacity: i === cur.hops.length - 1 ? [0, 1, 1, 1] : [0, 1, 1, 0] }}
                  exit={{ opacity: 0 }}
                  transition={{ duration: HOP, delay: i * HOP, ease: 'easeInOut' }} />
              )
            })}
          </AnimatePresence>
        </svg>
      </div>
      {scenarios.length > 0 && (
        <div className="flex flex-wrap items-center gap-3 border-t border-white/5 px-4 py-3">
          <div className="flex gap-1">
            <button onClick={() => { if (step >= steps.length - 1) setStep(-1); setPlaying((p) => !p) }} className="rounded-lg bg-indigo-500/20 p-2 text-indigo-200 hover:bg-indigo-500/30" aria-label="Play">{playing ? <Pause size={15} /> : <Play size={15} />}</button>
            <button onClick={() => { setPlaying(false); setStep((s) => Math.min(s + 1, steps.length - 1)) }} className="rounded-lg bg-ink-800 p-2 text-slate-300 hover:bg-ink-700" aria-label="Next step"><SkipForward size={15} /></button>
            <button onClick={() => { setPlaying(false); setStep(-1) }} className="rounded-lg bg-ink-800 p-2 text-slate-300 hover:bg-ink-700" aria-label="Reset"><RotateCcw size={15} /></button>
          </div>
          <div className="min-w-0 flex-1 text-sm">
            <AnimatePresence mode="wait">
              <motion.p key={`${sc}-${step}`} initial={{ opacity: 0, y: 4 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0 }} className="text-slate-300">
                {cur ? <><span className="mr-2 rounded bg-ink-800 px-1.5 py-0.5 font-mono text-[11px] text-slate-400">{step + 1}/{steps.length}</span>{cur.text}</> : <span className="text-slate-500">Press play to watch "{scenarios[sc]?.name}" step by step.</span>}
              </motion.p>
            </AnimatePresence>
          </div>
        </div>
      )}
    </figure>
  )
}
