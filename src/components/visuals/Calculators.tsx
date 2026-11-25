import { useState } from 'react'
import { motion } from 'framer-motion'

/** Availability "nines" calculator, including serial vs parallel composition. */
export function NinesCalculator() {
  const [a, setA] = useState(99.9)
  const [n, setN] = useState(3)
  const down = (p: number) => {
    const s = (1 - p / 100) * 365 * 24 * 3600
    return s > 86400 ? `${(s / 86400).toFixed(1)} days` : s > 3600 ? `${(s / 3600).toFixed(1)} hours` : s > 60 ? `${(s / 60).toFixed(1)} min` : `${s.toFixed(1)} s`
  }
  const serial = Math.pow(a / 100, n) * 100
  const parallel = (1 - Math.pow(1 - a / 100, n)) * 100
  return (
    <figure className="code-surface my-6 rounded-2xl border border-ink-700 bg-[#0a0e18] p-5">
      <div className="mb-4 text-xs font-medium text-slate-400">Availability calculator</div>
      <div className="flex flex-wrap gap-6 text-sm text-slate-300">
        <label className="flex items-center gap-2">component availability <input type="range" min={90} max={99.999} step={0.001} value={a} onChange={(e) => setA(+e.target.value)} /> <b className="font-mono text-white">{a.toFixed(3)}%</b></label>
        <label className="flex items-center gap-2">components <input type="range" min={1} max={6} value={n} onChange={(e) => setN(+e.target.value)} /> <b className="font-mono text-white">{n}</b></label>
      </div>
      <div className="mt-5 grid gap-3 md:grid-cols-3">
        {[
          { t: 'One component', v: a, d: 'downtime per year' },
          { t: `${n} in SERIES (all must work)`, v: serial, d: 'chain gets WORSE' },
          { t: `${n} in PARALLEL (any one works)`, v: parallel, d: 'redundancy gets BETTER' },
        ].map((c) => (
          <motion.div key={c.t} layout className="rounded-xl border border-ink-700 bg-ink-900 p-4">
            <div className="text-xs text-slate-500">{c.t}</div>
            <div className="mt-1 font-mono text-2xl text-white">{c.v.toFixed(c.v > 99.99 ? 5 : 3)}%</div>
            <div className="mt-1 text-xs text-slate-400">{down(c.v)} {c.d.includes('per') ? c.d : `down/yr · ${c.d}`}</div>
          </motion.div>
        ))}
      </div>
    </figure>
  )
}

/** Back-of-the-envelope estimator. */
export function EstimationCalculator() {
  const [dau, setDau] = useState(100)        // millions
  const [actions, setActions] = useState(10)
  const [ratio, setRatio] = useState(10)     // reads per write
  const [size, setSize] = useState(1)        // KB per write
  const [peak, setPeak] = useState(3)
  const writesPerDay = dau * 1e6 * actions / (1 + ratio)
  const writeQps = writesPerDay / 86400
  const readQps = writeQps * ratio
  const storageYear = writesPerDay * size * 1024 * 365
  const fmt = (x: number) => x >= 1e12 ? `${(x / 1e12).toFixed(1)} TB` : x >= 1e9 ? `${(x / 1e9).toFixed(1)} GB` : `${(x / 1e6).toFixed(1)} MB`
  const n = (x: number) => x >= 1e6 ? `${(x / 1e6).toFixed(1)}M` : x >= 1e3 ? `${(x / 1e3).toFixed(1)}K` : x.toFixed(0)
  const Row = ({ label, v, set, min, max, step = 1, unit }: { label: string; v: number; set: (x: number) => void; min: number; max: number; step?: number; unit: string }) => (
    <label className="flex items-center gap-3 text-sm text-slate-300"><span className="w-48">{label}</span><input className="flex-1" type="range" min={min} max={max} step={step} value={v} onChange={(e) => set(+e.target.value)} /><b className="w-24 text-right font-mono text-white">{v} {unit}</b></label>
  )
  return (
    <figure className="code-surface my-6 rounded-2xl border border-ink-700 bg-[#0a0e18] p-5">
      <div className="mb-4 text-xs font-medium text-slate-400">Back-of-the-envelope estimator</div>
      <div className="space-y-2">
        <Row label="Daily active users" v={dau} set={setDau} min={1} max={1000} unit="M" />
        <Row label="Requests per user per day" v={actions} set={setActions} min={1} max={100} unit="" />
        <Row label="Reads per write" v={ratio} set={setRatio} min={1} max={200} unit=": 1" />
        <Row label="Bytes stored per write" v={size} set={setSize} min={0.1} max={500} step={0.1} unit="KB" />
        <Row label="Peak / average" v={peak} set={setPeak} min={1} max={10} unit="x" />
      </div>
      <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        {[
          ['Write QPS (avg / peak)', `${n(writeQps)} / ${n(writeQps * peak)}`],
          ['Read QPS (avg / peak)', `${n(readQps)} / ${n(readQps * peak)}`],
          ['New storage per year', fmt(storageYear)],
          ['5-year storage x3 replicas', fmt(storageYear * 5 * 3)],
        ].map(([t, v]) => (
          <div key={t} className="rounded-xl border border-ink-700 bg-ink-900 p-3"><div className="text-xs text-slate-500">{t}</div><div className="mt-1 font-mono text-lg text-white">{v}</div></div>
        ))}
      </div>
      <p className="mt-3 text-xs text-slate-500">Rule of thumb: 1 day ≈ 86,400 s ≈ 10^5 s, so 1M requests/day ≈ 12 QPS.</p>
    </figure>
  )
}

const latencies: [string, number][] = [
  ['L1 cache reference', 0.5], ['Branch mispredict', 5], ['L2 cache reference', 7], ['Mutex lock/unlock', 25], ['Main memory reference', 100],
  ['Compress 1 KB (Snappy)', 3_000], ['Send 1 KB over 1 Gbps', 10_000], ['Read 4 KB random from SSD', 150_000], ['Read 1 MB sequentially from memory', 250_000],
  ['Round trip within same datacenter', 500_000], ['Read 1 MB sequentially from SSD', 1_000_000], ['HDD disk seek', 10_000_000], ['Read 1 MB sequentially from HDD', 20_000_000],
  ['Packet CA → Netherlands → CA', 150_000_000],
]
export function LatencyLadder() {
  const max = Math.log10(latencies[latencies.length - 1][1] * 2)
  const fmt = (ns: number) => ns >= 1e6 ? `${ns / 1e6} ms` : ns >= 1e3 ? `${ns / 1e3} µs` : `${ns} ns`
  return (
    <figure className="code-surface my-6 rounded-2xl border border-ink-700 bg-[#0a0e18] p-5">
      <div className="mb-3 text-xs font-medium text-slate-400">Latency numbers every engineer should know (log scale)</div>
      <div className="space-y-1.5">
        {latencies.map(([l, ns], i) => (
          <div key={l} className="flex items-center gap-3 text-xs">
            <span className="w-56 shrink-0 text-slate-300">{l}</span>
            <div className="h-3 flex-1 rounded bg-ink-800"><motion.div className="h-full rounded bg-gradient-to-r from-cyan-400 to-indigo-500" initial={{ width: 0 }} whileInView={{ width: `${(Math.log10(ns * 2 + 1) / max) * 100}%` }} viewport={{ once: true }} transition={{ delay: i * 0.04 }} /></div>
            <span className="w-16 text-right font-mono text-slate-400">{fmt(ns)}</span>
          </div>
        ))}
      </div>
      <p className="mt-3 text-xs text-slate-500">Memory is ~1000x faster than SSD random reads; a cross-continent round trip costs ~150 ms. Design to avoid disk seeks and long network hops on hot paths.</p>
    </figure>
  )
}

/** CAP: pick which property to give up during a partition. */
export function CapTriangle() {
  const [mode, setMode] = useState<'CP' | 'AP'>('CP')
  return (
    <figure className="code-surface my-6 overflow-hidden rounded-2xl border border-ink-700 bg-[#0a0e18]">
      <div className="flex items-center gap-2 border-b border-white/5 px-4 py-2 text-xs text-slate-400">
        <span className="font-medium">A network partition happens. What does the system do?</span>
        <span className="ml-auto flex gap-1 rounded-lg bg-ink-800 p-0.5">
          {(['CP', 'AP'] as const).map((m) => <button key={m} onClick={() => setMode(m)} className={`rounded-md px-2.5 py-1 ${mode === m ? 'bg-indigo-500/30 text-white' : ''}`}>{m}</button>)}
        </span>
      </div>
      <div className="grid gap-4 p-5 md:grid-cols-[1fr_1fr]">
        <svg viewBox="0 0 320 200" className="w-full">
          <rect x={20} y={60} width={90} height={60} rx={12} fill="#141b2e" stroke="#818cf8" />
          <text x={65} y={86} textAnchor="middle" fill="#e0e7ff" fontSize={12}>Node 1</text><text x={65} y={104} textAnchor="middle" fill="#94a3b8" fontSize={10}>x = 2 (new)</text>
          <rect x={210} y={60} width={90} height={60} rx={12} fill="#141b2e" stroke="#818cf8" />
          <text x={255} y={86} textAnchor="middle" fill="#e0e7ff" fontSize={12}>Node 2</text><text x={255} y={104} textAnchor="middle" fill="#94a3b8" fontSize={10}>x = 1 (old)</text>
          <line x1={110} y1={90} x2={210} y2={90} stroke="#f87171" strokeDasharray="6 5" strokeWidth={2} />
          <text x={160} y={80} textAnchor="middle" fill="#f87171" fontSize={18}>✂</text>
          <text x={255} y={160} textAnchor="middle" fill="#cbd5e1" fontSize={11}>client asks Node 2: x?</text>
          <motion.text key={mode} initial={{ opacity: 0, y: 5 }} animate={{ opacity: 1, y: 0 }} x={255} y={185} textAnchor="middle" fontSize={12} fontWeight={700} fill={mode === 'CP' ? '#fbbf24' : '#34d399'}>
            {mode === 'CP' ? 'error / timeout' : 'returns x = 1 (stale)'}
          </motion.text>
        </svg>
        <div className="text-sm leading-relaxed text-slate-300">
          {mode === 'CP' ? (
            <><b className="text-amber-300">CP: Consistency over availability.</b> Node 2 cannot confirm it has the latest value, so it refuses to answer (or only the majority side answers). Nobody sees stale data, but some requests fail. Examples: ZooKeeper, etcd, HBase, MongoDB with majority reads, bank ledgers.</>
          ) : (
            <><b className="text-emerald-300">AP: Availability over consistency.</b> Node 2 answers with what it has, which may be stale. Every request gets a response; replicas converge after the partition heals. Examples: Cassandra, DynamoDB (default), DNS, shopping carts, like counters.</>
          )}
          <p className="mt-3 text-slate-400">Without a partition you can have both; then the real trade-off is latency vs consistency (PACELC).</p>
        </div>
      </div>
    </figure>
  )
}
