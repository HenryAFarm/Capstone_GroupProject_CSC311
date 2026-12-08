import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'

/** Text size and colors, remembered on this computer (what Java Preferences did). */
export const SIZES = [
  { value: '1', short: 'A', label: 'Normal' },
  { value: '2', short: 'A+', label: 'Larger' },
  { value: '3', short: 'A++', label: 'Largest' },
] as const

export const THEMES = [
  { value: 'light', label: 'Light' },
  { value: 'dark', label: 'Dark' },
  { value: 'contrast', label: 'High contrast' },
] as const

type Size = (typeof SIZES)[number]['value']
type Theme = (typeof THEMES)[number]['value']

interface Display {
  size: Size
  theme: Theme
  setSize: (size: Size) => void
  setTheme: (theme: Theme) => void
}

const DisplayContext = createContext<Display | null>(null)

function remembered<T extends string>(key: string, allowed: readonly { value: T }[]): T {
  const stored = localStorage.getItem(key)
  return allowed.find((option) => option.value === stored)?.value ?? allowed[0].value
}

export function DisplayProvider({ children }: { children: ReactNode }) {
  const [size, setSize] = useState<Size>(() => remembered('size', SIZES))
  const [theme, setTheme] = useState<Theme>(() => remembered('theme', THEMES))

  useEffect(() => {
    document.documentElement.dataset.size = size
    localStorage.setItem('size', size)
  }, [size])

  useEffect(() => {
    document.documentElement.dataset.theme = theme
    localStorage.setItem('theme', theme)
  }, [theme])

  return <DisplayContext.Provider value={{ size, theme, setSize, setTheme }}>{children}</DisplayContext.Provider>
}

export function useDisplay() {
  const display = useContext(DisplayContext)
  if (!display) throw new Error('useDisplay needs a DisplayProvider')
  return display
}
