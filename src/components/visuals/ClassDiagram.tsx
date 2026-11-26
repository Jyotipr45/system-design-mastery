import { motion } from 'framer-motion'

export type ClassKind = 'class' | 'interface' | 'abstract' | 'enum' | 'record'
export interface UmlClass {
  name: string
  kind?: ClassKind
  fields?: string[]
  methods?: string[]
  x: number
  y: number
  w?: number
  note?: string
}
export type RelType = 'inherits' | 'implements' | 'composition' | 'aggregation' | 'association' | 'dependency'
export interface UmlRel { from: string; to: string; type: RelType; label?: string; fromCard?: string; toCard?: string }

const LINE = 17
const HEAD = 40
const PAD = 8

// Mono 11.5px is ~6.95px per character; the bold 13.5px class name is ~8.6px per character.
export function neededWidth(c: UmlClass) {
  const longest = Math.max(0, ...(c.fields ?? []).map((t) => t.length), ...(c.methods ?? []).map((t) => t.length))
  return Math.ceil(Math.max(longest * 6.95 + 22, c.name.length * 8.6 + 28))
}
function boxSize(c: UmlClass) {
  const w = Math.max(c.w ?? 210, neededWidth(c))
  const f = c.fields?.length ?? 0
  const m = c.methods?.length ?? 0
  const h = HEAD + (f ? f * LINE + PAD * 2 : PAD) + (m ? m * LINE + PAD * 2 : 0)
  return { w, h }
}

const kindStyle: Record<ClassKind, { stroke: string; fill: string; tag?: string; text: string }> = {
  class: { stroke: '#6366f1', fill: '#141b2e', text: '#e0e7ff' },
  abstract: { stroke: '#a855f7', fill: '#1a1530', tag: '«abstract»', text: '#f3e8ff' },
  interface: { stroke: '#22d3ee', fill: '#0f1f2a', tag: '«interface»', text: '#cffafe' },
  enum: { stroke: '#f59e0b', fill: '#221b0f', tag: '«enum»', text: '#fef3c7' },
  record: { stroke: '#10b981', fill: '#0f2219', tag: '«record»', text: '#d1fae5' },
}

function clip(cx: number, cy: number, w: number, h: number, tx: number, ty: number) {
  const dx = tx - cx, dy = ty - cy
  if (dx === 0 && dy === 0) return { x: cx, y: cy }
  const sx = (w / 2) / Math.abs(dx || 1e-9), sy = (h / 2) / Math.abs(dy || 1e-9)
  const s = Math.min(sx, sy)
  return { x: cx + dx * s, y: cy + dy * s }
}

export function ClassDiagram({ classes, relations = [], title, height }: { classes: UmlClass[]; relations?: UmlRel[]; title?: string; height?: number }) {
  const sized = classes.map((c) => ({ ...c, ...boxSize(c) }))
  const byName = Object.fromEntries(sized.map((c) => [c.name, c]))
  const W = Math.max(...sized.map((c) => c.x + c.w)) + 30
  const H = height ?? Math.max(...sized.map((c) => c.y + c.h)) + 30

  return (
    <figure className="code-surface my-6 overflow-hidden rounded-2xl border border-ink-700 bg-[#0a0e18]">
      {title && <figcaption className="border-b border-white/5 px-4 py-2 text-xs font-medium text-slate-400">{title} · class diagram</figcaption>}
      <div className="scroll-thin overflow-x-auto p-3">
        <svg viewBox={`0 0 ${W} ${H}`} style={{ minWidth: Math.min(W, 640) }} className="mx-auto block w-full" role="img" aria-label={title ?? 'Class diagram'}>
          <defs>
            <marker id="tri" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="12" markerHeight="12" orient="auto-start-reverse">
              <path d="M1,1 L11,6 L1,11 Z" fill="#0a0e18" stroke="#94a3b8" strokeWidth="1.2" />
            </marker>
            <marker id="arrow" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="10" markerHeight="10" orient="auto-start-reverse">
              <path d="M1,1 L11,6 L1,11" fill="none" stroke="#94a3b8" strokeWidth="1.4" />
            </marker>
            <marker id="diamondFilled" viewBox="0 0 16 10" refX="1" refY="5" markerWidth="16" markerHeight="10" orient="auto">
              <path d="M1,5 L8,1 L15,5 L8,9 Z" fill="#94a3b8" />
            </marker>
            <marker id="diamondHollow" viewBox="0 0 16 10" refX="1" refY="5" markerWidth="16" markerHeight="10" orient="auto">
              <path d="M1,5 L8,1 L15,5 L8,9 Z" fill="#0a0e18" stroke="#94a3b8" strokeWidth="1.2" />
            </marker>
          </defs>

          {relations.map((r, i) => {
            const a = byName[r.from], b = byName[r.to]
            if (!a || !b) return null
            const ac = { x: a.x + a.w / 2, y: a.y + a.h / 2 }, bc = { x: b.x + b.w / 2, y: b.y + b.h / 2 }
            const p1 = clip(ac.x, ac.y, a.w + 4, a.h + 4, bc.x, bc.y)
            const p2 = clip(bc.x, bc.y, b.w + 6, b.h + 6, ac.x, ac.y)
            const dashed = r.type === 'implements' || r.type === 'dependency'
            const endMarker = r.type === 'inherits' || r.type === 'implements' ? 'url(#tri)' : r.type === 'association' || r.type === 'dependency' ? 'url(#arrow)' : undefined
            const startMarker = r.type === 'composition' ? 'url(#diamondFilled)' : r.type === 'aggregation' ? 'url(#diamondHollow)' : undefined
            const color = r.type === 'inherits' || r.type === 'implements' ? '#94a3b8' : r.type === 'composition' ? '#a5b4fc' : '#94a3b8'
            const mx = (p1.x + p2.x) / 2, my = (p1.y + p2.y) / 2
            return (
              <g key={i}>
                <motion.line x1={p1.x} y1={p1.y} x2={p2.x} y2={p2.y} stroke={color} strokeWidth={1.4} strokeDasharray={dashed ? '6 4' : undefined}
                  markerEnd={endMarker} markerStart={startMarker}
                  initial={{ opacity: 0 }} whileInView={{ opacity: 1 }} viewport={{ once: true }} transition={{ duration: 0.6, delay: 0.3 + i * 0.05 }} />  {/* fade, not pathLength: pathLength overwrites the 'implements' dashes */}
                {r.label && (
                  <g>
                    <rect x={mx - r.label.length * 3.4 - 6} y={my - 10} width={r.label.length * 6.8 + 12} height={18} rx={5} fill="#0a0e18" />
                    <text x={mx} y={my + 3} textAnchor="middle" fontSize={11} fill="#cbd5e1" fontFamily="Inter Variable, sans-serif">{r.label}</text>
                  </g>
                )}
                {r.fromCard && <text x={p1.x + (p2.x > p1.x ? 8 : -8)} y={p1.y + (p2.y > p1.y ? 16 : -8)} fontSize={11} fill="#fbbf24" textAnchor="middle">{r.fromCard}</text>}
                {r.toCard && <text x={p2.x + (p1.x > p2.x ? 10 : -10)} y={p2.y + (p1.y > p2.y ? 16 : -8)} fontSize={11} fill="#fbbf24" textAnchor="middle">{r.toCard}</text>}
              </g>
            )
          })}

          {sized.map((c, i) => {
            const st = kindStyle[c.kind ?? 'class']
            const f = c.fields ?? [], m = c.methods ?? []
            const fy = c.y + HEAD
            const my = fy + (f.length ? f.length * LINE + PAD * 2 : PAD)
            return (
              <motion.g key={c.name} initial={{ opacity: 0, y: 10 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true }} transition={{ delay: i * 0.06 }}>
                <rect x={c.x} y={c.y} width={c.w} height={c.h} rx={10} fill={st.fill} stroke={st.stroke} strokeWidth={1.5} />
                <rect x={c.x} y={c.y} width={c.w} height={HEAD} rx={10} fill={st.stroke} fillOpacity={0.16} />
                {st.tag && <text x={c.x + c.w / 2} y={c.y + 14} textAnchor="middle" fontSize={10} fill={st.stroke} fontFamily="JetBrains Mono Variable, monospace">{st.tag}</text>}
                <text x={c.x + c.w / 2} y={c.y + (st.tag ? 31 : 25)} textAnchor="middle" fontSize={13.5} fontWeight={700} fill={st.text} fontStyle={c.kind === 'abstract' || c.kind === 'interface' ? 'italic' : 'normal'} fontFamily="Inter Variable, sans-serif">{c.name}</text>
                {f.length > 0 && <line x1={c.x} x2={c.x + c.w} y1={fy} y2={fy} stroke={st.stroke} strokeOpacity={0.5} />}
                {f.map((t, k) => <text key={k} x={c.x + 10} y={fy + PAD + 12 + k * LINE} fontSize={11.5} fill="#cbd5e1" fontFamily="JetBrains Mono Variable, monospace">{t}</text>)}
                {m.length > 0 && <line x1={c.x} x2={c.x + c.w} y1={my} y2={my} stroke={st.stroke} strokeOpacity={0.5} />}
                {m.map((t, k) => <text key={k} x={c.x + 10} y={my + PAD + 12 + k * LINE} fontSize={11.5} fill="#a5f3fc" fontFamily="JetBrains Mono Variable, monospace">{t}</text>)}
              </motion.g>
            )
          })}
        </svg>
      </div>
      <div className="flex flex-wrap gap-x-4 gap-y-1 border-t border-white/5 px-4 py-2 text-[11px] text-slate-500">
        <span>△ solid: extends</span><span>△ dashed: implements</span><span>◆ composition (owns)</span><span>◇ aggregation (uses, shared)</span><span>→ association</span><span>⇢ dependency</span><span>+ public, - private, # protected</span>
      </div>
    </figure>
  )
}
