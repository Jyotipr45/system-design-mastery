import { useState } from 'react'
import { AnimatePresence, motion } from 'framer-motion'
import { Bike, Car, RotateCcw, Truck, Zap } from 'lucide-react'

type VT = 'BIKE' | 'CAR' | 'EV' | 'TRUCK'
type ST = 'SMALL' | 'EV' | 'MEDIUM' | 'LARGE'
const allowed: Record<VT, ST[]> = { BIKE: ['SMALL', 'MEDIUM', 'LARGE'], CAR: ['MEDIUM', 'LARGE'], EV: ['EV', 'MEDIUM', 'LARGE'], TRUCK: ['LARGE'] }
const layout: { floor: number; spots: ST[] }[] = [
  { floor: 0, spots: ['SMALL', 'SMALL', 'EV', 'MEDIUM', 'MEDIUM', 'MEDIUM', 'LARGE'] },
  { floor: 1, spots: ['SMALL', 'SMALL', 'MEDIUM', 'MEDIUM', 'MEDIUM', 'LARGE'] },
]
const icon = { BIKE: Bike, CAR: Car, EV: Zap, TRUCK: Truck }
const color: Record<ST, string> = { SMALL: '#34d399', EV: '#22d3ee', MEDIUM: '#818cf8', LARGE: '#f59e0b' }

export function ParkingLotSim() {
  const [occ, setOcc] = useState<Record<string, { vt: VT; plate: string } | undefined>>({})
  const [log, setLog] = useState<string[]>(['Pick a vehicle type to park. The allocation strategy searches floors in order, smallest suitable spot first.'])
  const [n, setN] = useState(1)

  const park = (vt: VT) => {
    for (const f of layout)
      for (const st of allowed[vt])
        for (let i = 0; i < f.spots.length; i++) {
          if (f.spots[i] !== st) continue
          const id = `F${f.floor}-${i}`
          if (!occ[id]) {
            const plate = `${vt[0]}${String(n).padStart(3, '0')}`
            setOcc((o) => ({ ...o, [id]: { vt, plate } }))
            setN((x) => x + 1)
            setLog((l) => [`${vt} ${plate} -> floor ${f.floor}, ${st} spot (best fit: tried ${allowed[vt].join(' > ')})`, ...l].slice(0, 5))
            return
          }
        }
    setLog((l) => [`${vt}: ParkingFullException, no ${allowed[vt].join('/')} spot free`, ...l].slice(0, 5))
  }
  const unpark = (id: string) => {
    const v = occ[id]
    if (!v) return
    setOcc((o) => ({ ...o, [id]: undefined }))
    setLog((l) => [`${v.vt} ${v.plate} left ${id}. Spot released, fee computed by PricingStrategy.`, ...l].slice(0, 5))
  }

  return (
    <figure className="code-surface my-6 overflow-hidden rounded-2xl border border-ink-700 bg-[#0a0e18]">
      <div className="flex flex-wrap items-center gap-2 border-b border-white/5 px-4 py-2">
        <span className="mr-2 text-xs font-medium text-slate-400">Parking lot simulator</span>
        {(Object.keys(allowed) as VT[]).map((vt) => {
          const I = icon[vt]
          return <button key={vt} onClick={() => park(vt)} className="flex items-center gap-1.5 rounded-lg border border-indigo-500/40 bg-indigo-500/10 px-2.5 py-1 text-xs text-indigo-100 hover:bg-indigo-500/20"><I size={13} /> Park {vt.toLowerCase()}</button>
        })}
        <button onClick={() => { setOcc({}); setLog(['Reset.']) }} className="ml-auto rounded-lg bg-ink-800 p-1.5 text-slate-300" aria-label="Reset"><RotateCcw size={13} /></button>
      </div>
      <div className="space-y-4 p-4">
        {layout.map((f) => (
          <div key={f.floor}>
            <div className="mb-1.5 text-[11px] uppercase tracking-wider text-slate-500">Floor {f.floor}</div>
            <div className="flex flex-wrap gap-2">
              {f.spots.map((st, i) => {
                const id = `F${f.floor}-${i}`
                const v = occ[id]
                const I = v ? icon[v.vt] : null
                const w = st === 'SMALL' ? 64 : st === 'LARGE' ? 120 : 88
                return (
                  <button key={id} onClick={() => unpark(id)} title={v ? 'Click to unpark' : 'Free'} style={{ width: w, borderColor: color[st] + (v ? 'ff' : '55') }}
                    className="relative h-16 rounded-xl border-2 border-dashed bg-ink-900 text-left">
                    <span className="absolute left-1.5 top-1 text-[9px] font-medium" style={{ color: color[st] }}>{st}</span>
                    <AnimatePresence>
                      {v && I && (
                        <motion.span initial={{ y: 30, opacity: 0 }} animate={{ y: 0, opacity: 1 }} exit={{ y: -30, opacity: 0 }} className="absolute inset-0 grid place-items-center">
                          <span className="flex flex-col items-center"><I size={20} color={color[st]} /><span className="font-mono text-[9px] text-slate-300">{v.plate}</span></span>
                        </motion.span>
                      )}
                    </AnimatePresence>
                  </button>
                )
              })}
            </div>
          </div>
        ))}
      </div>
      <div className="border-t border-white/5 px-4 py-3 font-mono text-[11.5px] leading-relaxed text-slate-400">
        {log.map((l, i) => <div key={i} className={i === 0 ? 'text-slate-200' : ''}>{l}</div>)}
        <div className="mt-1 text-[10.5px] text-slate-500">Tip: click a parked vehicle to unpark it.</div>
      </div>
    </figure>
  )
}
