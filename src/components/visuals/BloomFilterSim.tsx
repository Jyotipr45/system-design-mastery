import { useState } from 'react'
import { motion } from 'framer-motion'

const M = 32
const hashes = (s: string) => [7, 13, 31].map((seed) => { let x = seed; for (const c of s) x = (x * 31 + c.charCodeAt(0)) % 100003; return x % M })

export function BloomFilterSim() {
  const [bits, setBits] = useState<boolean[]>(Array(M).fill(false))
  const [added, setAdded] = useState<string[]>([])
  const [input, setInput] = useState('alice')
  const [hl, setHl] = useState<number[]>([])
  const [msg, setMsg] = useState('Add a few names, then check names you added and names you did not.')

  const add = () => {
    const hs = hashes(input); setHl(hs)
    setBits((b) => b.map((v, i) => v || hs.includes(i)))
    setAdded((a) => (a.includes(input) ? a : [...a, input]))
    setMsg(`add("${input}") set bits ${hs.join(', ')}.`)
  }
  const check = () => {
    const hs = hashes(input); setHl(hs)
    const all = hs.every((i) => bits[i])
    const truly = added.includes(input)
    setMsg(!all ? `check("${input}"): bit ${hs.find((i) => !bits[i])} is 0, so DEFINITELY NOT present. No disk/DB lookup needed.` : truly ? `check("${input}"): all bits set, PROBABLY present (and it really is).` : `check("${input}"): all bits set but it was never added: a FALSE POSITIVE. Fill rate makes these likelier.`)
  }
  const fill = bits.filter(Boolean).length

  return (
    <figure className="code-surface my-6 overflow-hidden rounded-2xl border border-ink-700 bg-[#0a0e18]">
      <div className="flex flex-wrap items-center gap-2 border-b border-white/5 px-4 py-2 text-xs text-slate-400">
        <span className="font-medium">Bloom filter ({M} bits, 3 hash functions)</span>
        <span className="ml-auto">fill {fill}/{M}</span>
        <button onClick={() => { setBits(Array(M).fill(false)); setAdded([]); setHl([]); setMsg('Cleared.') }} className="rounded-md bg-ink-800 px-2 py-1 text-slate-300">reset</button>
      </div>
      <div className="flex flex-wrap items-center gap-2 px-4 pt-4">
        <input value={input} onChange={(e) => setInput(e.target.value.trim().toLowerCase())} className="w-40 rounded-lg border border-ink-600 bg-ink-900 px-3 py-1.5 font-mono text-sm text-slate-100 outline-none" />
        <button onClick={add} className="rounded-lg bg-indigo-500/25 px-3 py-1.5 text-sm text-indigo-100">add</button>
        <button onClick={check} className="rounded-lg bg-emerald-500/20 px-3 py-1.5 text-sm text-emerald-100">check</button>
        <span className="text-xs text-slate-500">added: {added.join(', ') || 'none'}</span>
      </div>
      <div className="flex flex-wrap gap-1 px-4 py-5">
        {bits.map((b, i) => (
          <motion.div key={i} animate={{ backgroundColor: b ? '#6366f1' : '#141b2e', scale: hl.includes(i) ? 1.15 : 1, borderColor: hl.includes(i) ? '#fde68a' : '#2a3550' }}
            className="grid h-9 w-7 place-items-center rounded border font-mono text-[11px] text-white">{b ? 1 : 0}<span className={`text-[8px] ${b ? 'text-indigo-200' : 'text-slate-500'}`}>{i}</span></motion.div>
        ))}
      </div>
      <div className="border-t border-white/5 px-4 py-3 text-sm text-slate-300">{msg}</div>
    </figure>
  )
}
