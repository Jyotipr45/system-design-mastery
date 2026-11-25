import { Component, type ReactNode } from 'react'

/** Keeps one broken lesson from crashing the whole app. */
export class ErrorBoundary extends Component<{ children: ReactNode; resetKey: string }, { error: Error | null }> {
  state = { error: null as Error | null }
  static getDerivedStateFromError(error: Error) { return { error } }
  componentDidUpdate(prev: { resetKey: string }) {
    if (prev.resetKey !== this.props.resetKey && this.state.error) this.setState({ error: null })
  }
  render() {
    if (this.state.error) {
      return (
        <div className="rounded-2xl border border-rose-500/40 bg-rose-500/10 p-6 text-sm text-rose-200">
          <p className="font-semibold">This section failed to render.</p>
          <p className="mt-1 font-mono text-xs text-rose-300/80">{this.state.error.message}</p>
          <p className="mt-3 text-slate-300">Use the sidebar to continue with another lesson.</p>
        </div>
      )
    }
    return this.props.children
  }
}
