import { useState } from 'react'
import { AnimatePresence, motion } from 'framer-motion'

/** Interactive LRU: get/put keys and watch the recency list and evictions. */
export function LRUCacheSim() {
  const cap = 4
  const [list, setList] = useState<string[]>([])
  const [msg, setMsg] = useState('Try: put A, B, C, D, then get A, then put E. Which key gets evicted?')
  const [hits, setHits] = useState({ hit: 0, miss: 0 })
  const keys = ['A', 'B', 'C', 'D', 'E', 'F']

  const get = (k: string) => {
    if (list.includes(k)) {
      setList((l) => [k, ...l.filter((x) => x !== k)])
      setHits((h) => ({ ...h, hit: h.hit + 1 }))
      setMsg(`get(${k}): HIT. Node moved to the head (most recently used). O(1) via the hash map + unlink/relink.`)
    } else {
      setHits((h) => ({ ...h, miss: h.miss + 1 }))
      setMsg(`get(${k}): MISS. In a real system you would now load it from the database and put() it.`)
    }
  }
  const put = (k: string) => {
    setList((l) => {
      if (l.includes(k)) { setMsg(`put(${k}): key exists, value updated and moved to head.`); return [k, ...l.filter((x) => x !== k)] }
      if (l.length === cap) {
        const ev = l[l.length - 1]
        setMsg(`put(${k}): cache full, EVICT ${ev} (the tail = least recently used), then insert ${k} at the head.`)
        return [k, ...l.slice(0, -1)]
      }
      setMsg(`put(${k}): inserted at the head.`)
      return [k, ...l]
    })
  }

  return (
    <figure className="code-surface my-6 overflow-hidden rounded-2xl border border-ink-700 bg-[#0a0e18]">
      <div className="flex flex-wrap items-center gap-2 border-b border-white/5 px-4 py-2 text-xs text-slate-400">
        <span className="font-medium">LRU cache simulator (capacity {cap})</span>
        <span className="ml-auto">hits {hits.hit} · misses {hits.miss}</span>
        <button onClick={() => { setList([]); setHits({ hit: 0, miss: 0 }); setMsg('Cleared.') }} className="rounded-md bg-ink-800 px-2 py-1 text-slate-300">reset</button>
      </div>
      <div className="space-y-2 px-4 pt-4">
        <div className="flex flex-wrap items-center gap-1.5 text-xs"><span className="w-10 text-slate-500">put</span>{keys.map((k) => <button key={k} onClick={() => put(k)} className="h-7 w-9 rounded-md border border-indigo-500/40 bg-indigo-500/10 font-mono text-indigo-100 hover:bg-indigo-500/25">{k}</button>)}</div>
        <div className="flex flex-wrap items-center gap-1.5 text-xs"><span className="w-10 text-slate-500">get</span>{keys.map((k) => <button key={k} onClick={() => get(k)} className="h-7 w-9 rounded-md border border-emerald-500/40 bg-emerald-500/10 font-mono text-emerald-100 hover:bg-emerald-500/25">{k}</button>)}</div>
      </div>
      <div className="flex items-center gap-2 overflow-x-auto px-4 py-6">
        <span className="rounded-md bg-ink-800 px-2 py-1 font-mono text-[11px] text-slate-400">HEAD (MRU)</span>
        <AnimatePresence initial={false}>
          {list.map((k, i) => (
            <motion.div key={k} layout initial={{ opacity: 0, y: -20 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: 20, scale: 0.6 }} className="flex items-center gap-2">
              <span className="text-slate-600">⇄</span>
              <span className={`grid h-12 w-12 place-items-center rounded-xl border-2 font-mono text-lg ${i === list.length - 1 && list.length === cap ? 'border-rose-400/70 text-rose-100' : 'border-indigo-400/60 text-indigo-100'} bg-ink-900`}>{k}</span>
            </motion.div>
          ))}
        </AnimatePresence>
        <span className="text-slate-600">⇄</span>
        <span className="rounded-md bg-ink-800 px-2 py-1 font-mono text-[11px] text-slate-400">TAIL (LRU)</span>
      </div>
      <div className="border-t border-white/5 px-4 py-3 text-sm text-slate-300">{msg}</div>
    </figure>
  )
}
