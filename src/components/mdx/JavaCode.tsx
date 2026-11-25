import { useEffect, useMemo, useState } from 'react'
import { motion } from 'framer-motion'
import { FileCode2, FolderTree, Play } from 'lucide-react'
import { javaFilesIn, loadJava, relativeName } from '../../lib/java'
import { CodeBlock } from './CodeBlock'

/** Shows one Java file from /java/src/com/jyoti/sdm/<path>. */
export function JavaFile({ path, title, maxLines }: { path: string; title?: string; maxLines?: number }) {
  const [code, setCode] = useState('// loading...')
  useEffect(() => { loadJava(path).then(setCode) }, [path])
  return <CodeBlock code={code} lang="java" title={title ?? path.split('/').pop()} maxLines={maxLines} />
}

/** Shows every Java file in a package folder as an explorer, plus how to run it. */
export function JavaFolder({ dir, title }: { dir: string; title?: string }) {
  const files = useMemo(() => javaFilesIn(dir), [dir])
  const [sel, setSel] = useState(0)
  const [code, setCode] = useState('')
  useEffect(() => { if (files[sel]) loadJava(files[sel]).then(setCode) }, [files, sel])
  if (!files.length) return <p className="text-rose-300">No Java files found in {dir}</p>
  const hasDemo = files.some((f) => f.endsWith('/Demo.java'))
  return (
    <div className="my-6 overflow-hidden rounded-2xl border border-ink-700 bg-ink-900">
      <div className="flex flex-wrap items-center gap-2 border-b border-ink-700 px-4 py-3">
        <FolderTree size={16} className="text-amber-300" />
        <span className="font-medium text-slate-100">{title ?? 'Full implementation'}</span>
        <span className="font-mono text-xs text-slate-500">java/src/com/jyoti/sdm/{dir}</span>
        <span className="ml-auto text-xs text-slate-500">{files.length} files</span>
      </div>
      <div className="grid md:grid-cols-[190px_1fr]">
        <ul className="scroll-thin max-h-[34rem] overflow-y-auto border-b border-ink-700 p-2 md:border-b-0 md:border-r">
          {files.map((f, i) => {
            const name = relativeName(f, dir)
            return (
              <li key={f}>
                <button onClick={() => setSel(i)} className={`relative flex w-full items-center gap-2 rounded-lg px-2.5 py-1.5 text-left font-mono text-[12px] ${i === sel ? 'text-indigo-200' : 'text-slate-400 hover:text-slate-200'}`}>
                  {i === sel && <motion.span layoutId={`sel-${dir}`} className="absolute inset-0 rounded-lg bg-indigo-500/15" />}
                  <FileCode2 size={12} className="relative shrink-0" /><span className="relative truncate">{name}</span>
                </button>
              </li>
            )
          })}
        </ul>
        <div className="min-w-0 px-3 [&_.code-surface]:my-3">
          <CodeBlock code={code || '// loading...'} lang="java" title={relativeName(files[sel], dir)} maxLines={60} />
        </div>
      </div>
      {hasDemo && (
        <div className="flex flex-wrap items-center gap-2 border-t border-ink-700 bg-ink-850 px-4 py-2.5 text-xs text-slate-400">
          <Play size={13} className="text-emerald-400" /> Run it locally:
          <code className="rounded bg-ink-800 px-2 py-0.5 font-mono text-emerald-300">npm run java {dir}</code>
          <span className="text-slate-500">(needs JDK 17+)</span>
        </div>
      )}
    </div>
  )
}
