import { useEffect, useState } from 'react'
import { Route, Routes, useLocation } from 'react-router-dom'
import { Sidebar } from './components/layout/Sidebar'
import { TopBar } from './components/layout/TopBar'
import { SearchDialog } from './components/layout/SearchDialog'
import { HomePage } from './pages/HomePage'
import { ModulePage } from './pages/ModulePage'
import { LessonPage } from './pages/LessonPage'

export default function App() {
  const [searchOpen, setSearchOpen] = useState(false)
  const [navOpen, setNavOpen] = useState(false)
  const loc = useLocation()

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') { e.preventDefault(); setSearchOpen((o) => !o) }
      if (e.key === '/' && !(e.target as HTMLElement)?.closest('input,textarea')) { e.preventDefault(); setSearchOpen(true) }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [])

  useEffect(() => { setNavOpen(false); window.scrollTo({ top: 0 }) }, [loc.pathname])

  return (
    <div className="min-h-screen">
      <TopBar onSearch={() => setSearchOpen(true)} onMenu={() => setNavOpen((o) => !o)} />
      <div className="flex">
        <Sidebar open={navOpen} onClose={() => setNavOpen(false)} />
        <main className="min-w-0 flex-1 lg:pl-72">
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/m/:moduleId" element={<ModulePage />} />
            <Route path="/m/:moduleId/:slug" element={<LessonPage />} />
            <Route path="*" element={<HomePage />} />
          </Routes>
        </main>
      </div>
      <SearchDialog open={searchOpen} onClose={() => setSearchOpen(false)} />
    </div>
  )
}
