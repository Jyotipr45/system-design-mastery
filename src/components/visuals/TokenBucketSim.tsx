import { useEffect, useRef, useState } from 'react'
import { AnimatePresence, motion } from 'framer-motion'
import { Pause, Play, Send, Zap } from 'lucide-react'

/** Live token bucket: tokens refill continuously; each request consumes one. */
export function TokenBucketSim() {
  const [capacity, setCapacity] = useState(5)
  const [rate, setRate] = useState(1)
  const [tokens, setTokensState] = useState(5)
  const tok = useRef(5)
  const setTokens = (f: (x: number) => number) => { tok.current = f(tok.current); setTokensState(tok.current) }
  const [running, setRunning] = useState(true)
  const [events, setEvents] = useState<{ id: number; ok: boolean }[]>([])
  const last = useRef(performance.now())
  const id = useRef(0)

  useEffect(() => {
    if (!running) return
    let raf = 0
    const loop = (t: number) => {
      const dt = (t - last.current) / 1000
      last.current = t
      setTokens((x) => Math.min(capacity, x + dt * rate))
      raf = requestAnimationFrame(loop)
    }
    last.current = performance.now()
    raf = requestAnimationFrame(loop)
    return () => cancelAnimationFrame(raf)
  }, [running, rate, capacity])

  const request = (n = 1) => {
    const batch: { id: number; ok: boolean }[] = []
    for (let i = 0; i < n; i++) {
      const ok = tok.current >= 1
      if (ok) tok.current -= 1
      batch.unshift({ id: ++id.current, ok })
    }
    setTokensState(tok.current)
    setEvents((e) => [...batch, ...e].slice(0, 24))
  }
  const accepted = events.filter((e) => e.ok).length

  return (
    <figure className="code-surface my-6 overflow-hidden rounded-2xl border border-ink-700 bg-[#0a0e18]">
      <div className="flex flex-wrap items-center gap-3 border-b border-white/5 px-4 py-2 text-xs text-slate-400">
        <span className="font-medium">Token bucket simulator</span>
        <label className="flex items-center gap-1.5">capacity <input type="range" min={1} max={10} value={capacity} onChange={(e) => setCapacity(+e.target.value)} /> <b className="text-slate-200">{capacity}</b></label>
        <label className="flex items-center gap-1.5">refill/sec <input type="range" min={0} max={5} step={0.5} value={rate} onChange={(e) => setRate(+e.target.value)} /> <b className="text-slate-200">{rate}</b></label>
        <button onClick={() => setRunning((r) => !r)} className="ml-auto rounded-md bg-ink-800 p-1.5 text-slate-300" aria-label="Pause">{running ? <Pause size={13} /> : <Play size={13} />}</button>
      </div>
      <div className="grid items-center gap-6 p-6 md:grid-cols-[180px_1fr]">
        <div className="relative mx-auto h-48 w-32 overflow-hidden rounded-b-3xl border-2 border-t-0 border-indigo-400/60">
          <motion.div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-indigo-500/60 to-cyan-400/40" animate={{ height: `${(tokens / capacity) * 100}%` }} transition={{ duration: 0.1 }} />
          <div className="absolute inset-0 flex flex-col-reverse items-center gap-1 p-2">
            {Array.from({ length: Math.floor(tokens) }).map((_, i) => <Zap key={i} size={14} className="text-amber-300" />)}
          </div>
          <div className="absolute inset-x-0 top-1 text-center font-mono text-sm text-white">{tokens.toFixed(1)}</div>
        </div>
        <div>
          <div className="flex flex-wrap gap-2">
            <button onClick={() => request(1)} className="flex items-center gap-1.5 rounded-lg bg-indigo-500/25 px-3 py-1.5 text-sm text-indigo-100 hover:bg-indigo-500/35"><Send size={14} /> Send 1 request</button>
            <button onClick={() => request(8)} className="rounded-lg border border-rose-500/40 bg-rose-500/10 px-3 py-1.5 text-sm text-rose-200 hover:bg-rose-500/20">Burst of 8</button>
          </div>
          <div className="mt-4 flex min-h-[64px] flex-wrap gap-1.5">
            <AnimatePresence initial={false}>
              {events.map((e) => (
                <motion.span key={e.id} layout initial={{ scale: 0, opacity: 0 }} animate={{ scale: 1, opacity: 1 }} exit={{ opacity: 0 }}
                  className={`grid h-7 w-12 place-items-center rounded-md font-mono text-[11px] ${e.ok ? 'bg-emerald-500/20 text-emerald-200' : 'bg-rose-500/20 text-rose-200'}`}>
                  {e.ok ? '200' : '429'}
                </motion.span>
              ))}
            </AnimatePresence>
          </div>
          <p className="mt-3 text-sm text-slate-400">Last {events.length} requests: <b className="text-emerald-300">{accepted} allowed</b>, <b className="text-rose-300">{events.length - accepted} rejected (HTTP 429)</b>. A full bucket absorbs a burst up to its capacity; after that you get the refill rate.</p>
        </div>
      </div>
    </figure>
  )
}
