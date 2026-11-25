import { useMemo, useState } from 'react'
import hljs from 'highlight.js/lib/core'
import java from 'highlight.js/lib/languages/java'
import bash from 'highlight.js/lib/languages/bash'
import sql from 'highlight.js/lib/languages/sql'
import json from 'highlight.js/lib/languages/json'
import yaml from 'highlight.js/lib/languages/yaml'
import ts from 'highlight.js/lib/languages/typescript'
import lua from 'highlight.js/lib/languages/lua'
import http from 'highlight.js/lib/languages/http'
import plaintext from 'highlight.js/lib/languages/plaintext'
import { Check, ChevronDown, Copy, FileCode2 } from 'lucide-react'

hljs.registerLanguage('java', java)
hljs.registerLanguage('bash', bash)
hljs.registerLanguage('sh', bash)
hljs.registerLanguage('sql', sql)
hljs.registerLanguage('json', json)
hljs.registerLanguage('yaml', yaml)
hljs.registerLanguage('ts', ts)
hljs.registerLanguage('lua', lua)
hljs.registerLanguage('http', http)
hljs.registerLanguage('text', plaintext)

export function CodeBlock({ code, lang = 'java', title, maxLines = 45, variant }: { code: string; lang?: string; title?: string; maxLines?: number; variant?: 'bad' | 'good' }) {
  const clean = code.replace(/\n$/, '')
  const html = useMemo(() => {
    try { return hljs.highlight(clean, { language: hljs.getLanguage(lang) ? lang : 'text' }).value } catch { return clean }
  }, [clean, lang])
  const lines = clean.split('\n').length
  const [open, setOpen] = useState(lines <= maxLines)
  const [copied, setCopied] = useState(false)
  const ring = variant === 'bad' ? 'border-rose-500/40' : variant === 'good' ? 'border-emerald-500/40' : 'border-ink-700'
  return (
    <div className={`code-surface group relative my-5 overflow-hidden rounded-xl border ${ring} bg-[#0a0e18]`}>
      <div className="flex items-center gap-2 border-b border-white/5 bg-white/[0.02] px-4 py-2 text-xs text-slate-400">
        {variant === 'bad' && <span className="rounded bg-rose-500/20 px-1.5 py-0.5 font-medium text-rose-300">Avoid</span>}
        {variant === 'good' && <span className="rounded bg-emerald-500/20 px-1.5 py-0.5 font-medium text-emerald-300">Better</span>}
        <FileCode2 size={13} /> <span className="font-mono">{title ?? lang}</span>
        <span className="ml-auto text-slate-500">{lines} lines</span>
        <button onClick={() => { navigator.clipboard?.writeText(clean); setCopied(true); setTimeout(() => setCopied(false), 1400) }} className="rounded p-1 hover:bg-white/10" aria-label="Copy code">
          {copied ? <Check size={13} className="text-emerald-400" /> : <Copy size={13} />}
        </button>
      </div>
      <div className={`scroll-thin relative overflow-x-auto ${open ? '' : 'max-h-[26rem] overflow-y-hidden'}`}>
        <pre className="flex py-3 text-[13px] leading-6">
          <code aria-hidden className="select-none border-r border-white/5 px-3 text-right font-mono text-slate-600">
            {Array.from({ length: lines }, (_, i) => <div key={i}>{i + 1}</div>)}
          </code>
          <code className="hljs block flex-1 px-4 font-mono" dangerouslySetInnerHTML={{ __html: html }} />
        </pre>
        {!open && <div className="pointer-events-none absolute inset-x-0 bottom-0 h-24 bg-gradient-to-t from-[#0a0e18] to-transparent" />}
      </div>
      {!open && (
        <button onClick={() => setOpen(true)} className="flex w-full items-center justify-center gap-1 border-t border-white/5 py-2 text-xs text-indigo-300 hover:bg-white/5">
          <ChevronDown size={14} /> Show all {lines} lines
        </button>
      )}
    </div>
  )
}
