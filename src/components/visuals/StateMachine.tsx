import { useMemo, useState } from 'react'
import { motion } from 'framer-motion'
import { RotateCcw } from 'lucide-react'

export interface SMState { id: string; label?: string; x: number; y: number; initial?: boolean; final?: boolean; color?: string }

// transition syntax: "A>B: event"
interface T { a: string; b: string; ev: string }
const parseT = (s: string): T => {
  const i = s.indexOf(':')
  const [a, b] = s.slice(0, i).split('>').map((x) => x.trim())
  return { a, b, ev: s.slice(i + 1).trim() }
}

const SW = 132, SH = 50

function clipRect(cx: number, cy: number, w: number, h: number, tx: number, ty: number) {
  const dx = tx - cx, dy = ty - cy
  const s = Math.min((w / 2) / Math.abs(dx || 1e-9), (h / 2) / Math.abs(dy || 1e-9))
  return { x: cx + dx * s, y: cy + dy * s }
}

/** Interactive state machine: click an event button to fire it from the current state. */
export function StateMachine({ states, transitions, title, height = 340, width = 900 }: { states: SMState[]; transitions: string[]; title?: string; height?: number; width?: number }) {
  const T = useMemo(() => transitions.map(parseT), [transitions])
  const S = useMemo(() => Object.fromEntries(states.map((s) => [s.id, s])), [states])
  const start = states.find((s) => s.initial)?.id ?? states[0].id
  const [cur, setCur] = useState(start)
  const [log, setLog] = useState<string[]>([])
  const [last, setLast] = useState<number>(-1)
  const available = T.map((t, i) => ({ t, i })).filter(({ t }) => t.a === cur)

  // count pairs to curve parallel edges
  const pairKey = (a: string, b: string) => [a, b].sort().join('|')
  const pairCount: Record<string, number> = {}

  return (
    <figure className="code-surface my-6 overflow-hidden rounded-2xl border border-ink-700 bg-[#0a0e18]">
      <div className="flex items-center gap-2 border-b border-white/5 px-4 py-2 text-xs text-slate-400">
        <span className="font-medium">{title ?? 'State machine'}</span>
        <span className="ml-auto">Current: <b className="text-indigo-200">{S[cur]?.label ?? cur}</b></span>
        <button onClick={() => { setCur(start); setLog([]); setLast(-1) }} className="rounded-md bg-ink-800 p-1.5 text-slate-300" aria-label="Reset"><RotateCcw size={13} /></button>
      </div>
      <div className="scroll-thin overflow-x-auto">
        <svg viewBox={`0 0 ${width} ${height}`} className="block w-full" style={{ minWidth: 600 }}>
          <defs>
            <marker id="sm-a" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0,0 L10,5 L0,10 z" fill="#64748b" /></marker>
            <marker id="sm-on" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0,0 L10,5 L0,10 z" fill="#a5b4fc" /></marker>
          </defs>
          {T.map((t, i) => {
            const A = S[t.a], B = S[t.b]
            if (!A || !B) return null
            const on = i === last
            if (t.a === t.b) {
              return (
                <g key={i}>
                  <path d={`M${A.x - 18},${A.y - SH / 2} C${A.x - 40},${A.y - SH / 2 - 55} ${A.x + 40},${A.y - SH / 2 - 55} ${A.x + 18},${A.y - SH / 2 - 2}`} fill="none" stroke={on ? '#a5b4fc' : '#475569'} strokeWidth={on ? 2.2 : 1.4} markerEnd={on ? 'url(#sm-on)' : 'url(#sm-a)'} />
                  <text x={A.x} y={A.y - SH / 2 - 46} textAnchor="middle" fontSize={11} fill={on ? '#e0e7ff' : '#94a3b8'} fontFamily="Inter Variable, sans-serif">{t.ev}</text>
                </g>
              )
            }
            const k = pairKey(t.a, t.b)
            const n = (pairCount[k] = (pairCount[k] ?? 0) + 1)
            const dx = B.x - A.x, dy = B.y - A.y
            const len = Math.hypot(dx, dy)
            const ux = dx / len, uy = dy / len
            const off = (t.a < t.b ? 1 : -1) * (18 + (n - 1) * 22)
            const nx = -uy * off, ny = ux * off
            const p1 = clipRect(A.x, A.y, SW + 6, SH + 6, A.x + dx + nx, A.y + dy + ny)
            const p2 = clipRect(B.x, B.y, SW + 10, SH + 10, B.x - dx + nx, B.y - dy + ny)
            const sx = p1.x, sy = p1.y, ex = p2.x, ey = p2.y
            const cx = (sx + ex) / 2 + nx, cy = (sy + ey) / 2 + ny
            return (
              <g key={i}>
                <path d={`M${sx},${sy} Q${cx},${cy} ${ex},${ey}`} fill="none" stroke={on ? '#a5b4fc' : '#475569'} strokeWidth={on ? 2.2 : 1.4} markerEnd={on ? 'url(#sm-on)' : 'url(#sm-a)'} />
                <rect x={cx - t.ev.length * 3.2 - 5} y={cy - 9} width={t.ev.length * 6.4 + 10} height={17} rx={5} fill="#0a0e18" />
                <text x={cx} y={cy + 4} textAnchor="middle" fontSize={11} fill={on ? '#e0e7ff' : '#94a3b8'} fontFamily="Inter Variable, sans-serif">{t.ev}</text>
              </g>
            )
          })}
          {states.map((s) => {
            const on = s.id === cur
            const c = s.color ?? '#818cf8'
            return (
              <g key={s.id}>
                {s.initial && <circle cx={s.x - SW / 2 - 18} cy={s.y} r={6} fill="#e2e8f0" />}
                {s.initial && <line x1={s.x - SW / 2 - 12} y1={s.y} x2={s.x - SW / 2 - 2} y2={s.y} stroke="#e2e8f0" markerEnd="url(#sm-a)" />}
                <motion.rect x={s.x - SW / 2} y={s.y - SH / 2} width={SW} height={SH} rx={25} fill={on ? '#1e1b4b' : '#111827'}
                  animate={{ stroke: on ? c : '#334155', strokeWidth: on ? 2.6 : 1.4, scale: on ? 1.04 : 1 }} style={{ transformOrigin: `${s.x}px ${s.y}px` }} />
                {s.final && <rect x={s.x - SW / 2 + 4} y={s.y - SH / 2 + 4} width={SW - 8} height={SH - 8} rx={21} fill="none" stroke={on ? c : '#334155'} />}
                <text x={s.x} y={s.y + 4} textAnchor="middle" fontSize={12.5} fontWeight={600} fill={on ? '#fff' : '#cbd5e1'} fontFamily="Inter Variable, sans-serif">{s.label ?? s.id}</text>
              </g>
            )
          })}
        </svg>
      </div>
      <div className="border-t border-white/5 px-4 py-3">
        <div className="flex flex-wrap items-center gap-2 text-xs">
          <span className="text-slate-500">Fire an event:</span>
          {available.length ? available.map(({ t, i }) => (
            <button key={i} onClick={() => { setCur(t.b); setLast(i); setLog((l) => [...l.slice(-5), `${S[t.a]?.label ?? t.a} --${t.ev}--> ${S[t.b]?.label ?? t.b}`]) }}
              className="rounded-lg border border-indigo-500/40 bg-indigo-500/10 px-2.5 py-1 text-indigo-200 hover:bg-indigo-500/20">{t.ev}</button>
          )) : <span className="text-slate-400">No events from here (end state). Press reset.</span>}
        </div>
        {log.length > 0 && <div className="mt-2 space-y-0.5 font-mono text-[11px] text-slate-500">{log.map((l, i) => <div key={i}>{l}</div>)}</div>}
      </div>
    </figure>
  )
}
