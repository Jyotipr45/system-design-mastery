#!/usr/bin/env node
// Compiles every Java file under java/src and runs one demo or all demos.
//   npm run java lld/parkinglot     -> runs com.jyoti.sdm.lld.parkinglot.Demo
//   npm run java:all                -> runs every Demo and reports pass/fail
import { spawnSync } from 'node:child_process'
import { readdirSync, statSync, mkdirSync, writeFileSync, rmSync } from 'node:fs'
import { join, relative, sep } from 'node:path'

const root = join(process.cwd(), 'java')
const src = join(root, 'src')
const out = join(root, 'out')

function walk(dir) {
  return readdirSync(dir).flatMap((f) => {
    const p = join(dir, f)
    return statSync(p).isDirectory() ? walk(p) : p.endsWith('.java') ? [p] : []
  })
}

const files = walk(src)
rmSync(out, { recursive: true, force: true })
mkdirSync(out, { recursive: true })
const listFile = join(out, 'sources.txt')
writeFileSync(listFile, files.map((f) => `"${f.replace(/\\/g, '/')}"`).join('\n'))

console.log(`Compiling ${files.length} Java files...`)
const c = spawnSync('javac', ['--release', '17', '-encoding', 'UTF-8', '-d', out, `@${listFile}`], { stdio: 'inherit', shell: process.platform === 'win32' })
if (c.status !== 0) { console.error('Compilation failed. Make sure JDK 17+ is installed and javac is on PATH.'); process.exit(1) }

const demos = files
  .filter((f) => f.endsWith(`${sep}Demo.java`))
  .map((f) => relative(src, f).replace(/\.java$/, '').split(sep).join('.'))
  .sort()

const target = process.argv[2]
if (!target) {
  console.log('\nAvailable demos (run with: npm run java <folder>):')
  for (const d of demos) console.log('  ' + d.replace('com.jyoti.sdm.', '').replace(/\.Demo$/, '').replace(/\./g, '/'))
  process.exit(0)
}

const run = (cls) => spawnSync('java', ['-cp', out, cls], { encoding: 'utf8', timeout: 60000, shell: process.platform === 'win32' })

if (target === 'all') {
  let failed = 0
  for (const d of demos) {
    const r = run(d)
    const ok = r.status === 0
    if (!ok) failed++
    console.log(`${ok ? 'PASS' : 'FAIL'}  ${d}`)
    if (!ok) console.log((r.stdout || '') + (r.stderr || ''))
  }
  console.log(`\n${demos.length - failed}/${demos.length} demos passed`)
  process.exit(failed ? 1 : 0)
}

const cls = 'com.jyoti.sdm.' + target.replace(/[\\/]/g, '.').replace(/\.Demo$/, '') + '.Demo'
if (!demos.includes(cls)) { console.error(`No demo found: ${cls}`); process.exit(1) }
const r = spawnSync('java', ['-cp', out, cls], { stdio: 'inherit', shell: process.platform === 'win32' })
process.exit(r.status ?? 0)
