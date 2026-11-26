import { useEffect, useMemo, useState } from 'react'
import { motion } from 'framer-motion'
import { Pause, Play, RotateCcw, SkipForward } from 'lucide-react'

// message syntax:
//   "A>B: label"          request (solid)
//   "A-->B: label"        reply (dashed)
//   "A>A: label"          self call
//   "note A: text"        note over participant
//   "| explanation"       appended after label, shown in caption only
interface Msg { from: string; to: string; label: string; reply: boolean; note: boolean; why?: string }

function parse(s: string): Msg {
  const [main, why] = s.split('|').map((x) => x.trim())
  if (main.startsWith('note ')) {
    const i = main.indexOf(':')
    const who = main.slice(5, i).trim()
    return { from: who, to: who, label: main.slice(i + 1).trim(), reply: false, note: true, why }
  }
  const i = main.indexOf(':')
  const head = main.slice(0, i)
  const label = main.slice(i + 1).trim()
  const reply = head.includes('-->')
  const [from, to] = head.split(reply ? '-->' : '>').map((x) => x.trim())
  return { from, to, label, reply, note: false, why }
}

// Fit text into maxW: shrink a little first, then wrap onto two lines.
const CH = 0.56 // average glyph width as a fraction of font size (Inter)
function fit(text: string, maxW: number, base = 11.5): { size: number; lines: string[] } {
  const size = Math.max(9.5, Math.min(base, maxW / (text.length * CH)))
  if (text.length * CH * size <= maxW) return { size, lines: [text] }
  const words = text.split(' ')
  let a = ''
  for (const w of words) { if (((a + ' ' + w).trim().length) * CH * size > maxW && a) break; a = (a + ' ' + w).trim() }
  return { size, lines: [a, text.slice(a.length).trim()] }
}

export function Sequence({ participants, messages, title }: { participants: string[]; messages: string[]; title?: string }) {
  const M = useMemo(() => messages.map(parse), [messages])
  const [step, setStep] = useState(M.length - 1)
  const [playing, setPlaying] = useState(false)
  useEffect(() => {
    if (!playing) return
    const t = setTimeout(() => setStep((s) => { if (s + 1 >= M.length) { setPlaying(false); return s } return s + 1 }), 1100)
    return () => clearTimeout(t)
  }, [playing, step, M.length])

  const colW = Math.max(150, Math.min(220, 900 / participants.length))
  const W = colW * participants.length
  const rowH = 44
  const top = 56
  const H = top + M.length * rowH + 30
  const xOf = (p: string) => participants.indexOf(p) * colW + colW / 2
  const cur = M[step]

  return (
    <figure className="code-surface my-6 overflow-hidden rounded-2xl border border-ink-700 bg-[#0a0e18]">
      <div className="flex items-center gap-2 border-b border-white/5 px-4 py-2 text-xs text-slate-400">
        <span className="font-medium">{title ?? 'Sequence diagram'}</span>
        <span className="ml-auto flex gap-1">
          <button onClick={() => { if (step >= M.length - 1) setStep(-1); setPlaying((p) => !p) }} className="rounded-md bg-indigo-500/20 p-1.5 text-indigo-200" aria-label="Play">{playing ? <Pause size={13} /> : <Play size={13} />}</button>
          <button onClick={() => { setPlaying(false); setStep((s) => Math.min(s + 1, M.length - 1)) }} className="rounded-md bg-ink-800 p-1.5 text-slate-300" aria-label="Next"><SkipForward size={13} /></button>
          <button onClick={() => { setPlaying(false); setStep(-1) }} className="rounded-md bg-ink-800 p-1.5 text-slate-300" aria-label="Reset"><RotateCcw size={13} /></button>
        </span>
      </div>
      <div className="scroll-thin overflow-x-auto px-2 py-3">
        <svg viewBox={`0 0 ${W} ${H}`} className="mx-auto block" style={{ width: '100%', minWidth: Math.min(W, 640), maxWidth: W }}>
          <defs>
            <marker id="sq-a" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0,0 L10,5 L0,10 z" fill="#a5b4fc" /></marker>
            <marker id="sq-r" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0,0 L10,5 L0,10" fill="none" stroke="#5eead4" strokeWidth="1.5" /></marker>
          </defs>
          {participants.map((p) => (
            <g key={p}>
              <line x1={xOf(p)} x2={xOf(p)} y1={top - 10} y2={H - 10} stroke="#2a3550" strokeDasharray="4 4" />
              <rect x={xOf(p) - colW / 2 + 12} y={8} width={colW - 24} height={34} rx={10} fill="#141b2e" stroke="#6366f1" />
              <text x={xOf(p)} y={30} textAnchor="middle" fontSize={Math.max(9.5, Math.min(12.5, (colW - 40) / (p.length * 0.6)))} fontWeight={600} fill="#e0e7ff" fontFamily="Inter Variable, sans-serif">{p}</text>
            </g>
          ))}
          {M.map((m, i) => {
            const y = top + i * rowH + 24
            const visible = i <= step
            const active = i === step
            const x1 = xOf(m.from), x2 = xOf(m.to)
            const op = visible ? (active ? 1 : 0.55) : 0.08
            if (m.note) {
              const w = Math.min(W - 8, m.label.length * 11 * CH + 24)
              const cxN = Math.min(Math.max(x1, w / 2 + 4), W - w / 2 - 4) // keep the note inside the canvas
              const t = fit(m.label, w - 16, 11)
              return (
                <motion.g key={i} animate={{ opacity: op }}>
                  <rect x={cxN - w / 2} y={y - 15} width={w} height={26} rx={6} fill="#2a2310" stroke="#f59e0b" strokeOpacity={0.6} />
                  <text x={cxN} y={y + 3} textAnchor="middle" fontSize={t.size} fill="#fde68a" fontFamily="Inter Variable, sans-serif">{t.lines.join(' ')}</text>
                </motion.g>
              )
            }
            if (x1 === x2) {
              return (
                <motion.g key={i} animate={{ opacity: op }}>
                  <path d={`M${x1},${y - 8} h34 v16 h-30`} fill="none" stroke="#a5b4fc" strokeWidth={1.5} markerEnd="url(#sq-a)" />
                  {(() => {
                    const room = W - (x1 + 42) - 4
                    const left = room < m.label.length * 11.5 * CH && x1 - 8 > room // more space on the left: put the label there
                    const t = fit(m.label, left ? x1 - 12 : room)
                    return <text x={left ? x1 - 8 : x1 + 42} y={y + 4} textAnchor={left ? 'end' : 'start'} fontSize={t.size} fill="#e2e8f0" fontFamily="Inter Variable, sans-serif">{t.lines.join(' ')}</text>
                  })()}
                </motion.g>
              )
            }
            const dir = x2 > x1 ? 1 : -1
            return (
              <motion.g key={i} animate={{ opacity: op }}>
                <motion.line x1={x1} y1={y} x2={x2 - dir * 4} y2={y} stroke={m.reply ? '#5eead4' : '#a5b4fc'} strokeWidth={active ? 2.2 : 1.5}
                  strokeDasharray={m.reply ? '6 4' : undefined} markerEnd={m.reply ? 'url(#sq-r)' : 'url(#sq-a)'}
                  initial={false} animate={{ x2: visible ? x2 - dir * 4 : x1 }} transition={{ duration: 0.5 }} />  {/* grow the arrow; pathLength would erase the reply dashes */}
                {(() => {
                  const t = fit(m.label, Math.abs(x2 - x1) - 8)
                  return t.lines.map((ln, k) => (
                    <text key={k} x={(x1 + x2) / 2} y={y - 7 - (t.lines.length - 1 - k) * (t.size + 2)} textAnchor="middle" fontSize={t.size} fill={active ? '#fff' : '#cbd5e1'} fontFamily="Inter Variable, sans-serif">{ln}</text>
                  ))
                })()}
                {active && <motion.circle r={5} fill="#c7d2fe" initial={{ cx: x1, cy: y }} animate={{ cx: x2, cy: y }} transition={{ duration: 0.6 }} />}
              </motion.g>
            )
          })}
        </svg>
      </div>
      <div className="min-h-[44px] border-t border-white/5 px-4 py-3 text-sm text-slate-300">
        {cur ? <><span className="mr-2 rounded bg-ink-800 px-1.5 py-0.5 font-mono text-[11px] text-slate-400">{step + 1}/{M.length}</span><b className="font-medium text-slate-100">{cur.label}</b>{cur.why ? <span className="text-slate-400"> · {cur.why}</span> : null}</> : <span className="text-slate-500">Press play to step through the messages.</span>}
      </div>
    </figure>
  )
}
