import { motion } from 'framer-motion'

const nodes = [
  { x: 70, y: 200, l: 'Client', c: '#818cf8' },
  { x: 190, y: 200, l: 'LB', c: '#f472b6' },
  { x: 310, y: 110, l: 'API', c: '#38bdf8' },
  { x: 310, y: 290, l: 'API', c: '#38bdf8' },
  { x: 430, y: 60, l: 'Cache', c: '#f87171' },
  { x: 440, y: 200, l: 'Kafka', c: '#a78bfa' },
  { x: 430, y: 340, l: 'DB', c: '#fbbf24' },
]
const edges = [[0, 1], [1, 2], [1, 3], [2, 4], [2, 5], [3, 5], [3, 6], [2, 6], [5, 6]]

export function HeroGraph() {
  return (
    <motion.div initial={{ opacity: 0, scale: 0.96 }} animate={{ opacity: 1, scale: 1 }} transition={{ duration: 0.6, delay: 0.1 }}
      className="relative rounded-3xl border border-ink-700 bg-ink-900/70 p-4 shadow-2xl shadow-indigo-950/50">
      <svg viewBox="0 0 500 400" className="w-full">
        {edges.map(([a, b], i) => (
          <g key={i}>
            <line x1={nodes[a].x} y1={nodes[a].y} x2={nodes[b].x} y2={nodes[b].y} stroke="#2a3550" strokeWidth={2} />
            <motion.circle r={4} fill="#c7d2fe"
              animate={{ cx: [nodes[a].x, nodes[b].x], cy: [nodes[a].y, nodes[b].y], opacity: [0, 1, 0] }}
              transition={{ duration: 1.8, repeat: Infinity, delay: i * 0.35, ease: 'easeInOut' }} />
          </g>
        ))}
        {nodes.map((n, i) => (
          <motion.g key={i} initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.2 + i * 0.08 }}>
            <circle cx={n.x} cy={n.y} r={30} fill="#0b0f19" stroke={n.c} strokeWidth={2} />
            <motion.circle cx={n.x} cy={n.y} r={30} fill="none" stroke={n.c} animate={{ r: [30, 42], opacity: [0.5, 0] }} transition={{ duration: 2.4, repeat: Infinity, delay: i * 0.3 }} />
            <text x={n.x} y={n.y + 4} textAnchor="middle" fontSize={12} fontWeight={600} fill="#e2e8f0" fontFamily="Inter Variable, sans-serif">{n.l}</text>
          </motion.g>
        ))}
      </svg>
      <div className="absolute bottom-4 left-5 right-5 flex justify-between text-[11px] text-slate-500"><span>requests flowing through a real architecture</span><span className="text-emerald-400">● live</span></div>
    </motion.div>
  )
}
