import { useEffect, useState } from 'react'
import splashImage from '../assets/splash.png'

/** The opening screen: shown once per browser tab, for 2.5 seconds or until a click or key press. */
export default function Splash() {
  const [shown, setShown] = useState(() => !sessionStorage.getItem('splashSeen'))

  useEffect(() => {
    if (!shown) return
    const dismiss = () => {
      sessionStorage.setItem('splashSeen', 'yes')
      setShown(false)
    }
    const timer = window.setTimeout(dismiss, 2500)
    window.addEventListener('keydown', dismiss)
    window.addEventListener('pointerdown', dismiss)
    return () => {
      window.clearTimeout(timer)
      window.removeEventListener('keydown', dismiss)
      window.removeEventListener('pointerdown', dismiss)
    }
  }, [shown])

  if (!shown) return null
  return (
    <div className="splash">
      <img src={splashImage} alt="" />
      <p>Image describer</p>
    </div>
  )
}
