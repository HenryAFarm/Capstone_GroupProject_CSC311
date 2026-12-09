import { useEffect } from 'react'
import { Link, Navigate, Route, Routes, useLocation } from 'react-router'
import { useAuth } from './auth'
import MenuBar from './components/MenuBar'
import RequireAuth from './components/RequireAuth'
import Splash from './components/Splash'
import { useDescriber } from './describer'
import { SIZES, THEMES, useDisplay } from './display'
import DescribePage from './pages/DescribePage'
import ForgotPasswordPage from './pages/ForgotPasswordPage'
import ForgotUsernamePage from './pages/ForgotUsernamePage'
import HistoryPage from './pages/HistoryPage'
import LoginPage from './pages/LoginPage'
import ProfilePage from './pages/ProfilePage'
import RegisterPage from './pages/RegisterPage'
import ReportPage from './pages/ReportPage'
import ResetPasswordPage from './pages/ResetPasswordPage'

export default function App() {
  const { username } = useAuth()
  const { size, theme, setSize, setTheme } = useDisplay()
  useShortcuts()

  return (
    <>
      <Splash />
      <header>
        <div className="top-bar">
          <Link className="brand" to="/">Image Describer</Link>
          {username ? (
            <div className="group">
              <strong>Signed in as {username}</strong>
              <Link className="btn" to="/profile">My account</Link>
            </div>
          ) : (
            <div className="group">
              <Link className="btn" to="/login">Sign in</Link>
              <Link className="btn primary" to="/register">Create account</Link>
            </div>
          )}
        </div>
        <MenuBar />
        <div className="display-bar">
          <div className="group" role="group" aria-label="Text size">
            <strong>Text size</strong>
            {SIZES.map((option) => (
              <button key={option.value} type="button" className="seg" aria-pressed={size === option.value}
                aria-label={`Text size: ${option.label}`} onClick={() => setSize(option.value)}>
                {option.short}
              </button>
            ))}
          </div>
          <div className="group" role="group" aria-label="Colors">
            <strong>Colors</strong>
            {THEMES.map((option) => (
              <button key={option.value} type="button" className="seg" aria-pressed={theme === option.value}
                onClick={() => setTheme(option.value)}>
                {option.label}
              </button>
            ))}
          </div>
        </div>
      </header>

      <Routes>
        <Route path="/" element={<DescribePage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/forgot-username" element={<ForgotUsernamePage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />
        <Route path="/reset-password" element={<ResetPasswordPage />} />
        <Route path="/profile" element={<RequireAuth purpose="view your account"><ProfilePage /></RequireAuth>} />
        <Route path="/history" element={<RequireAuth purpose="view your history"><HistoryPage /></RequireAuth>} />
        <Route path="/report" element={<RequireAuth purpose="make a report"><ReportPage /></RequireAuth>} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>

      <footer>
        <span>Ctrl+O&ensp;choose a photo</span>
        <span>Ctrl+R&ensp;read aloud</span>
        <span>Esc&ensp;stop reading</span>
        <span>Tab&ensp;next control</span>
      </footer>
    </>
  )
}

/** Ctrl+R is only taken over when there is something to read; otherwise the browser reloads as usual. */
function useShortcuts() {
  const describer = useDescriber()
  const onDescribePage = useLocation().pathname === '/'

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        describer.stopReading()
        return
      }
      if (!event.ctrlKey || event.shiftKey || event.altKey || !onDescribePage) return
      const key = event.key.toLowerCase()
      if (key === 'o') {
        event.preventDefault()
        describer.choosePhoto()
      } else if (key === 'r' && describer.parts && !describer.speaking) {
        event.preventDefault()
        describer.readAloud()
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  })
}
