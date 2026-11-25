// Every Java source file in /java/src is loaded lazily as raw text, so lessons
// always show the exact code that compiles and runs.
const loaders = import.meta.glob('/java/src/**/*.java', { query: '?raw', import: 'default' }) as Record<string, () => Promise<string>>

const ROOT = '/java/src/com/jyoti/sdm/'

export function javaFilesIn(dir: string): string[] {
  const prefix = ROOT + dir.replace(/^\/|\/$/g, '') + '/'
  return Object.keys(loaders)
    .filter((p) => p.startsWith(prefix))
    .sort((a, b) => {
      const depth = (s: string) => s.split('/').length
      if (depth(a) !== depth(b)) return depth(a) - depth(b)
      const demo = (s: string) => (s.endsWith('/Demo.java') ? 1 : 0)
      if (demo(a) !== demo(b)) return demo(a) - demo(b)
      return a.localeCompare(b)
    })
}

export function loadJava(path: string): Promise<string> {
  const full = path.startsWith('/java/') ? path : ROOT + path
  const l = loaders[full]
  if (!l) return Promise.resolve(`// File not found: ${full}`)
  return l()
}

export const relativeName = (full: string, dir: string) => full.replace(ROOT + dir.replace(/\/$/, '') + '/', '')
export const packageOf = (dir: string) => 'com.jyoti.sdm.' + dir.replace(/\//g, '.')
