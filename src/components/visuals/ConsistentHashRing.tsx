import { useMemo, useState } from 'react'
import { motion } from 'framer-motion'
import { Minus, Plus } from 'lucide-react'

const COLORS = ['#818cf8', '#22d3ee', '#f472b6', '#fbbf24', '#34d399', '#fb923c', '#a78bfa', '#f87171']
function h(s: string) { let x = 2166136261; for (let i = 0; i < s.length; i++) { x ^= s.charCodeAt(i); x = Math.imul(x, 16777619) } return ((x >>> 0) % 3600) / 10 }

export function ConsistentHashRing() {
  const [nodes, setNodes] = useState(['A', 'B', 'C'])
  const [vnodes, setVnodes] = useState(1)
  const [prev, setPrev] = useState<Record<string, string> | null>(null)
  const keys = useMemo(() => Array.from({ length: 36 }, (_, i) => `key${i}`), [])

  const points = useMemo(() => nodes.flatMap((n) => Array.from({ length: vnodes }, (_, v) => ({ node: n, angle: h(`${n}#${v}`) }))).sort((a, b) => a.angle - b.angle), [nodes, vnodes])
  const owner = (angle: number) => (points.find((p) => p.angle >= angle) ?? points[0])?.node
  const assign = useMemo(() => Object.fromEntries(keys.map((k) => [k, owner(h(k))])), [keys, points])
  const counts = nodes.map((n) => Object.values(assign).filter((x) => x === n).length)
  const moved = prev ? keys.filter((k) => prev[k] !== assign[k]).length : 0
  const R = 120, cx = 160, cy = 160
  const xy = (deg: number, r = R) => [cx + r * Math.cos(((deg - 90) * Math.PI) / 180), cy + r * Math.sin(((deg - 90) * Math.PI) / 180)]
  const colorOf = (n: string) => COLORS[(n.charCodeAt(0) - 65) % COLORS.length]

  const change = (next: string[]) => { setPrev(assign); setNodes(next) }

  return (
    <figure className="code-surface my-6 overflow-hidden rounded-2xl border border-ink-700 bg-[#0a0e18]">
      <div className="flex flex-wrap items-center gap-2 border-b border-white/5 px-4 py-2 text-xs text-slate-400">
        <span className="font-medium">Consistent hashing ring</span>
        <button disabled={nodes.length >= 8} onClick={() => change([...nodes, String.fromCharCode(65 + nodes.length)])} className="flex items-center gap-1 rounded-md bg-emerald-500/15 px-2 py-1 text-emerald-200 disabled:opacity-40"><Plus size={12} /> add node</button>
        <button disabled={nodes.length <= 1} onClick={() => change(nodes.slice(0, -1))} className="flex items-center gap-1 rounded-md bg-rose-500/15 px-2 py-1 text-rose-200 disabled:opacity-40"><Minus size={12} /> remove node</button>
        <label className="ml-2 flex items-center gap-1.5">virtual nodes per server <input type="range" min={1} max={12} value={vnodes} onChange={(e) => { setPrev(null); setVnodes(+e.target.value) }} /> <b className="text-slate-200">{vnodes}</b></label>
      </div>
      <div className="grid items-center gap-4 p-4 md:grid-cols-[320px_1fr]">
        <svg viewBox="0 0 320 320" className="mx-auto w-full max-w-[320px]">
          <circle cx={cx} cy={cy} r={R} fill="none" stroke="#2a3550" strokeWidth={10} />
          {keys.map((k) => {
            const [x, y] = xy(h(k), R - 22)
            const changed = prev && prev[k] !== assign[k]
            return (
              <g key={k}>
                {changed && <motion.circle cx={x} cy={y} r={9} fill="none" stroke="#fff" strokeWidth={1.5} initial={{ opacity: 1 }} animate={{ opacity: [1, 0.25, 1] }} transition={{ duration: 1.6, repeat: Infinity }} />}
                <motion.circle cx={x} cy={y} r={changed ? 5 : 3.5} animate={{ fill: colorOf(assign[k]) }} />
              </g>
            )
          })}
          {points.map((p, i) => {
            const [x, y] = xy(p.angle)
            return (
              <motion.g key={`${p.node}-${i}`} initial={{ scale: 0 }} animate={{ scale: 1 }} style={{ transformOrigin: `${x}px ${y}px` }}>
                <circle cx={x} cy={y} r={vnodes > 4 ? 6 : 10} fill={colorOf(p.node)} stroke="#0a0e18" strokeWidth={2} />
                {vnodes <= 4 && <text x={x} y={y + 4} textAnchor="middle" fontSize={10} fontWeight={700} fill="#0a0e18">{p.node}</text>}
              </motion.g>
            )
          })}
          <text x={cx} y={cy - 4} textAnchor="middle" fontSize={12} fill="#94a3b8">36 keys</text>
          <text x={cx} y={cy + 12} textAnchor="middle" fontSize={10} fill="#64748b">owner = next node clockwise</text>
        </svg>
        <div className="space-y-3 text-sm">
          {nodes.map((n, i) => (
            <div key={n} className="flex items-center gap-2">
              <span className="w-14 font-mono" style={{ color: colorOf(n) }}>node {n}</span>
              <div className="h-3 flex-1 overflow-hidden rounded-full bg-ink-800"><motion.div className="h-full rounded-full" style={{ background: colorOf(n) }} animate={{ width: `${(counts[i] / keys.length) * 100}%` }} /></div>
              <span className="w-8 text-right font-mono text-slate-400">{counts[i]}</span>
            </div>
          ))}
          <p className="text-slate-400">{prev ? <>Last change moved <b className="text-white">{moved}</b> of 36 keys (white outlines). With modulo hashing almost every key would move.</> : 'Add or remove a node and watch how few keys move. Raise virtual nodes to even out the load.'}</p>
        </div>
      </div>
    </figure>
  )
}
