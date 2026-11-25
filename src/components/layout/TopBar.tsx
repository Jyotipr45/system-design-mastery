import { Link } from 'react-router-dom'
import { Menu, Moon, Search, Sun } from 'lucide-react'
import { useProgress, useTheme } from '../../lib/progress'
import { totalLessons } from '../../data/curriculum'

export function TopBar({ onSearch, onMenu }: { onSearch: () => void; onMenu: () => void }) {
  const { theme, toggle } = useTheme()
  const { count } = useProgress()
  const pct = Math.round((count / totalLessons) * 100)
  return (
    <header className="sticky top-0 z-40 border-b border-ink-700 bg-ink-950/80 backdrop-blur-xl">
      <div className="flex h-14 items-center gap-3 px-4">
        <button onClick={onMenu} className="rounded-lg p-2 text-slate-400 hover:bg-ink-800 lg:hidden" aria-label="Menu"><Menu size={18} /></button>
        <Link to="/" className="flex items-center gap-2.5">
          <img src="/favicon.svg" className="h-7 w-7" alt="" />
          <span className="hidden font-semibold tracking-tight text-slate-100 sm:inline">System Design <span className="bg-gradient-to-r from-indigo-400 to-cyan-300 bg-clip-text text-transparent">Mastery</span></span>
        </Link>
        <button onClick={onSearch} className="ml-auto flex w-full max-w-sm items-center gap-2 rounded-xl border border-ink-700 bg-ink-900 px-3 py-1.5 text-sm text-slate-400 transition hover:border-indigo-500/50">
          <Search size={15} /> <span className="flex-1 truncate text-left">Search lessons...</span>
          <kbd className="hidden rounded border border-ink-600 px-1.5 text-[10px] text-slate-400 sm:inline">Ctrl K</kbd>
        </button>
        <div className="hidden items-center gap-2 text-xs text-slate-400 md:flex" title="Lessons completed">
          <div className="h-1.5 w-24 overflow-hidden rounded-full bg-ink-800">
            <div className="h-full rounded-full bg-gradient-to-r from-indigo-500 to-cyan-400 transition-all" style={{ width: `${pct}%` }} />
          </div>
          {count}/{totalLessons}
        </div>
        <button onClick={toggle} className="rounded-lg p-2 text-slate-400 hover:bg-ink-800" aria-label="Toggle theme">
          {theme === 'dark' ? <Sun size={17} /> : <Moon size={17} />}
        </button>
      </div>
    </header>
  )
}
