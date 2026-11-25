/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{ts,tsx,mdx}'],
  theme: {
    extend: {
      fontFamily: {
        sans: ['"Inter Variable"', 'system-ui', 'sans-serif'],
        mono: ['"JetBrains Mono Variable"', 'ui-monospace', 'monospace'],
      },
      colors: {
        ink: { 950: '#07090f', 900: '#0b0f19', 850: '#0f1422', 800: '#131a2b', 700: '#1c2539', 600: '#2a3550' },
      },
      keyframes: {
        dash: { to: { strokeDashoffset: '-20' } },
      },
      animation: { dash: 'dash 1s linear infinite' },
    },
  },
  plugins: [],
}
