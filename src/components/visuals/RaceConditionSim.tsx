import { useEffect, useState } from 'react'
import { AnimatePresence, motion } from 'framer-motion'
import { Lock, Pause, Play, RotateCcw, SkipForward } from 'lucide-react'

type Ev = { t: 0 | 1 | -1; text: string; reg?: [number | null, number | null]; shared: number; lockOwner?: number | null }

const unsafe: Ev[] = [
  { t: -1, text: 'counter = 5. Two threads will each do counter++ once. Expected result: 7.', reg: [null, null], shared: 5 },
  { t: 0, text: 'T1 READS counter into its register: 5', reg: [5, null], shared: 5 },
  { t: 1, text: 'Context switch! T2 READS counter: still 5', reg: [5, 5], shared: 5 },
  { t: 0, text: 'T1 adds 1 in its register: 6', reg: [6, 5], shared: 5 },
  { t: 1, text: 'T2 adds 1 in its register: 6', reg: [6, 6], shared: 5 },
  { t: 0, text: 'T1 WRITES 6 to counter', reg: [6, 6], shared: 6 },
  { t: 1, text: 'T2 WRITES 6 to counter. T1\'s update is LOST. Final: 6, not 7.', reg: [6, 6], shared: 6 },
]
const safe: Ev[] = [
  { t: -1, text: 'counter = 5. Both threads must acquire the lock before counter++.', reg: [null, null], shared: 5, lockOwner: null },
  { t: 0, text: 'T1 acquires the lock', reg: [null, null], shared: 5, lockOwner: 0 },
  { t: 1, text: 'T2 tries to acquire the lock and BLOCKS (state: BLOCKED)', reg: [null, null], shared: 5, lockOwner: 0 },
  { t: 0, text: 'T1 reads 5, adds 1, writes 6. Nobody can interleave.', reg: [6, null], shared: 6, lockOwner: 0 },
  { t: 0, text: 'T1 releases the lock (and its writes become visible: happens-before)', reg: [6, null], shared: 6, lockOwner: null },
  { t: 1, text: 'T2 acquires the lock, reads 6 (the fresh value)', reg: [6, 6], shared: 6, lockOwner: 1 },
  { t: 1, text: 'T2 writes 7 and releases. Final: 7. Correct.', reg: [6, 7], shared: 7, lockOwner: null },
]

export function RaceConditionSim() {
  const [mode, setMode] = useState<'unsafe' | 'safe'>('unsafe')
  const evs = mode === 'unsafe' ? unsafe : safe
  const [i, setI] = useState(0)
  const [play, setPlay] = useState(false)
  useEffect(() => { setI(0); setPlay(false) }, [mode])
  useEffect(() => {
    if (!play) return
    const t = setTimeout(() => setI((x) => { if (x + 1 >= evs.length) { setPlay(false); return x } return x + 1 }), 1500)
    return () => clearTimeout(t)
  }, [play, i, evs.length])
  const e = evs[i]
  const lockOwner = e.lockOwner
  return (
    <figure className="code-surface my-6 overflow-hidden rounded-2xl border border-ink-700 bg-[#0a0e18]">
      <div className="flex flex-wrap items-center gap-2 border-b border-white/5 px-4 py-2 text-xs">
        <span className="font-medium text-slate-400">Race condition simulator</span>
        <span className="ml-auto flex gap-1 rounded-lg bg-ink-800 p-0.5">
          {(['unsafe', 'safe'] as const).map((m) => (
            <button key={m} onClick={() => setMode(m)} className={`rounded-md px-2.5 py-1 ${mode === m ? (m === 'unsafe' ? 'bg-rose-500/25 text-rose-200' : 'bg-emerald-500/25 text-emerald-200') : 'text-slate-400'}`}>
              {m === 'unsafe' ? 'counter++ (no lock)' : 'synchronized'}
            </button>
          ))}
        </span>
      </div>
      <div className="grid grid-cols-3 items-center gap-4 p-6">
        {[0, 1].map((t) => (
          <motion.div key={t} animate={{ scale: e.t === t ? 1.04 : 1, borderColor: e.t === t ? '#818cf8' : '#2a3550' }}
            className={`rounded-2xl border-2 bg-ink-900 p-4 text-center ${t === 1 ? 'order-3' : ''}`}>
            <div className="text-sm font-semibold text-slate-100">Thread T{t + 1}</div>
            <div className="mt-2 text-xs text-slate-500">register</div>
            <div className="font-mono text-2xl text-indigo-200">{e.reg?.[t] ?? '-'}</div>
            {lockOwner === t && <div className="mt-2 inline-flex items-center gap-1 rounded-full bg-amber-500/20 px-2 py-0.5 text-[11px] text-amber-200"><Lock size={11} /> holds lock</div>}
          </motion.div>
        ))}
        <div className="order-2 text-center">
          <div className="text-xs text-slate-500">shared memory</div>
          <motion.div key={e.shared} initial={{ scale: 1.3, color: '#fde68a' }} animate={{ scale: 1, color: '#e2e8f0' }}
            className="mx-auto mt-1 grid h-20 w-20 place-items-center rounded-2xl border-2 border-amber-500/50 bg-amber-500/10 font-mono text-3xl">{e.shared}</motion.div>
          <div className="mt-1 font-mono text-[11px] text-slate-500">counter</div>
        </div>
      </div>
      <div className="flex items-center gap-3 border-t border-white/5 px-4 py-3">
        <button onClick={() => { if (i >= evs.length - 1) setI(0); setPlay((p) => !p) }} className="rounded-lg bg-indigo-500/20 p-2 text-indigo-200" aria-label="Play">{play ? <Pause size={15} /> : <Play size={15} />}</button>
        <button onClick={() => { setPlay(false); setI((x) => Math.min(x + 1, evs.length - 1)) }} className="rounded-lg bg-ink-800 p-2 text-slate-300" aria-label="Next"><SkipForward size={15} /></button>
        <button onClick={() => { setPlay(false); setI(0) }} className="rounded-lg bg-ink-800 p-2 text-slate-300" aria-label="Reset"><RotateCcw size={15} /></button>
        <AnimatePresence mode="wait">
          <motion.p key={mode + i} initial={{ opacity: 0, y: 4 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0 }} className="text-sm text-slate-300">
            <span className="mr-2 rounded bg-ink-800 px-1.5 py-0.5 font-mono text-[11px] text-slate-400">{i + 1}/{evs.length}</span>{e.text}
          </motion.p>
        </AnimatePresence>
      </div>
    </figure>
  )
}
