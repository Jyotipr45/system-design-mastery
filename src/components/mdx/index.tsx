import { isValidElement, type ReactNode, type ComponentProps } from 'react'
import { Link as LinkIcon } from 'lucide-react'
import { Link } from 'react-router-dom'
import { CodeBlock } from './CodeBlock'
import { JavaFile, JavaFolder } from './JavaCode'
import { Callout, Deep, Steps, Step, QA, Takeaways, Tabs, Tab, Compare, Side, Cards, Card, Formula, ExpandContext } from './Blocks'
import { visuals } from '../visuals'

export { ExpandContext }

const slug = (n: ReactNode): string => {
  const text = (x: ReactNode): string =>
    typeof x === 'string' || typeof x === 'number' ? String(x)
      : Array.isArray(x) ? x.map(text).join('')
      : isValidElement(x) ? text((x.props as { children?: ReactNode }).children) : ''
  return text(n).toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/(^-|-$)/g, '')
}

function H2({ children }: { children?: ReactNode }) {
  const id = slug(children)
  return (
    <h2 id={id} className="group mb-4 mt-14 scroll-mt-24 text-2xl font-bold tracking-tight text-white">
      <a href={`#${id}`} onClick={(e) => { e.preventDefault(); document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' }) }} className="flex items-center gap-2">
        <span className="h-6 w-1 rounded-full bg-gradient-to-b from-indigo-400 to-cyan-400" />{children}
        <LinkIcon size={15} className="opacity-0 transition group-hover:opacity-50" />
      </a>
    </h2>
  )
}
function H3({ children }: { children?: ReactNode }) {
  return <h3 id={slug(children)} className="mb-3 mt-9 scroll-mt-24 text-lg font-semibold text-slate-100">{children}</h3>
}

function Pre(props: ComponentProps<'pre'>) {
  const child = props.children
  if (isValidElement(child)) {
    const p = child.props as { className?: string; children?: string }
    const lang = (p.className || '').replace('language-', '') || 'text'
    const raw = String(p.children ?? '')
    // optional first-line title:  // title: Foo.java
    const m = raw.match(/^(?:\/\/|#|--) title: (.+)\n/)
    const title = m ? m[1] : undefined
    const code = m ? raw.slice(m[0].length) : raw
    const variant = title?.startsWith('BAD ') ? 'bad' : title?.startsWith('GOOD ') ? 'good' : undefined
    return <CodeBlock code={code} lang={lang} title={variant ? title!.slice(variant === 'bad' ? 4 : 5) : title} variant={variant} />
  }
  return <pre {...props} />
}

function A({ href = '', children }: ComponentProps<'a'>) {
  if (href.startsWith('/')) return <Link to={href} className="font-medium text-indigo-300 underline decoration-indigo-500/40 underline-offset-4 hover:decoration-indigo-300">{children}</Link>
  return <a href={href} target="_blank" rel="noreferrer" className="font-medium text-indigo-300 underline decoration-indigo-500/40 underline-offset-4 hover:decoration-indigo-300">{children}</a>
}

export const mdxComponents = {
  h1: (p: ComponentProps<'h1'>) => <h2 className="mb-4 mt-10 text-3xl font-bold text-white" {...p} />,
  h2: H2,
  h3: H3,
  h4: (p: ComponentProps<'h4'>) => <h4 className="mb-2 mt-6 font-semibold text-slate-200" {...p} />,
  p: (p: ComponentProps<'p'>) => <p className="my-4 text-[16px] leading-[1.8] text-slate-300" {...p} />,
  a: A,
  ul: (p: ComponentProps<'ul'>) => <ul className="my-4 list-disc space-y-2 pl-6 text-[16px] leading-[1.75] text-slate-300 marker:text-indigo-400" {...p} />,
  ol: (p: ComponentProps<'ol'>) => <ol className="my-4 list-decimal space-y-2 pl-6 text-[16px] leading-[1.75] text-slate-300 marker:font-semibold marker:text-indigo-300" {...p} />,
  li: (p: ComponentProps<'li'>) => <li className="pl-1 [&>p]:my-1" {...p} />,
  strong: (p: ComponentProps<'strong'>) => <strong className="font-semibold text-slate-100" {...p} />,
  em: (p: ComponentProps<'em'>) => <em className="text-slate-200" {...p} />,
  blockquote: (p: ComponentProps<'blockquote'>) => <blockquote className="my-5 border-l-4 border-indigo-500/60 bg-indigo-500/5 py-2 pl-4 pr-3 italic text-slate-300 [&>p]:my-1" {...p} />,
  hr: () => <hr className="my-10 border-ink-700" />,
  code: (p: ComponentProps<'code'>) => <code className="rounded-md border border-ink-700 bg-ink-850 px-1.5 py-0.5 font-mono text-[0.86em] text-pink-200" {...p} />,
  pre: Pre,
  table: (p: ComponentProps<'table'>) => (
    <div className="scroll-thin my-6 overflow-x-auto rounded-xl border border-ink-700"><table className="w-full border-collapse text-left text-sm" {...p} /></div>
  ),
  thead: (p: ComponentProps<'thead'>) => <thead className="bg-ink-850 text-slate-200" {...p} />,
  th: (p: ComponentProps<'th'>) => <th className="border-b border-ink-700 px-4 py-2.5 font-semibold" {...p} />,
  td: (p: ComponentProps<'td'>) => <td className="border-b border-ink-700/60 px-4 py-2.5 align-top text-slate-300" {...p} />,
  tr: (p: ComponentProps<'tr'>) => <tr className="even:bg-ink-900/60" {...p} />,
  CodeBlock, JavaFile, JavaFolder, Callout, Deep, Steps, Step, QA, Takeaways, Tabs, Tab, Compare, Side, Cards, Card, Formula,
  ...visuals,
}
