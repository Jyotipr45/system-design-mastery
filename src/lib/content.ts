import type { ComponentType } from 'react'

const pages = import.meta.glob('/src/content/**/*.mdx') as Record<string, () => Promise<{ default: ComponentType }>>

export function lessonLoader(moduleId: string, slug: string) {
  return pages[`/src/content/${moduleId}/${slug}.mdx`]
}

export const contentPaths = Object.keys(pages)
