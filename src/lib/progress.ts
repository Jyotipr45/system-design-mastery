import { useCallback, useEffect, useState } from 'react'

const KEY = 'sdm-progress-v1'
type Store = Record<string, number> // lessonKey -> completed timestamp

function read(): Store {
  try { return JSON.parse(localStorage.getItem(KEY) || '{}') } catch { return {} }
}
function write(s: Store) {
  try { localStorage.setItem(KEY, JSON.stringify(s)) } catch { /* storage blocked */ }
  window.dispatchEvent(new Event('sdm-progress'))
}

export const lessonKey = (moduleId: string, slug: string) => `${moduleId}/${slug}`

export function useProgress() {
  const [store, setStore] = useState<Store>(read)
  useEffect(() => {
    const on = () => setStore(read())
    window.addEventListener('sdm-progress', on)
    window.addEventListener('storage', on)
    return () => { window.removeEventListener('sdm-progress', on); window.removeEventListener('storage', on) }
  }, [])
  const isDone = useCallback((k: string) => Boolean(store[k]), [store])
  const toggle = useCallback((k: string) => {
    const s = read()
    if (s[k]) delete s[k]; else s[k] = Date.now()
    write(s)
  }, [])
  const reset = useCallback(() => write({}), [])
  return { store, isDone, toggle, reset, count: Object.keys(store).length }
}

export function useTheme() {
  const [theme, setTheme] = useState<'dark' | 'light'>(() => {
    try { return (localStorage.getItem('sdm-theme') as 'dark' | 'light') || 'dark' } catch { return 'dark' }
  })
  useEffect(() => {
    const el = document.documentElement
    el.classList.toggle('dark', theme === 'dark')
    el.classList.toggle('light', theme === 'light')
    try { localStorage.setItem('sdm-theme', theme) } catch { /* ignore */ }
  }, [theme])
  return { theme, toggle: () => setTheme((t) => (t === 'dark' ? 'light' : 'dark')) }
}
