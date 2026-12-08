import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router'
import { useDescriber } from '../describer'
import { SIZES, THEMES, useDisplay } from '../display'

type Item =
  | { label: string; run: () => void; disabled?: boolean; checked?: boolean }
  | { heading: string }

/** The File / View / Help menu. A web page cannot close itself, so there is no "Exit". */
export default function MenuBar() {
  const navigate = useNavigate()
  const describer = useDescriber()
  const display = useDisplay()
  const [open, setOpen] = useState<string | null>(null)
  const bar = useRef<HTMLElement>(null)
  const about = useRef<HTMLDialogElement>(null)

  useEffect(() => {
    if (!open) return
    const onPointer = (event: PointerEvent) => {
      if (!bar.current?.contains(event.target as Node)) setOpen(null)
    }
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpen(null)
    }
    window.addEventListener('pointerdown', onPointer)
    window.addEventListener('keydown', onKey)
    return () => {
      window.removeEventListener('pointerdown', onPointer)
      window.removeEventListener('keydown', onKey)
    }
  }, [open])

  const menus: { title: string; items: Item[] }[] = [
    {
      title: 'File',
      items: [
        { label: 'Choose a photo...', run: describer.choosePhoto },
        { label: 'Save to my history', run: () => void describer.save(), disabled: !describer.canSave },
        { label: 'My saved descriptions', run: () => navigate('/history') },
        { label: 'Generate report', run: () => navigate('/report') },
      ],
    },
    {
      title: 'View',
      items: [
        { heading: 'Text size' },
        ...SIZES.map((option) => ({
          label: option.label, checked: display.size === option.value, run: () => display.setSize(option.value),
        })),
        { heading: 'Colors' },
        ...THEMES.map((option) => ({
          label: option.label, checked: display.theme === option.value, run: () => display.setTheme(option.value),
        })),
      ],
    },
    { title: 'Help', items: [{ label: 'About Image Describer', run: () => about.current?.showModal() }] },
  ]

  return (
    <nav className="menu-bar" aria-label="Menu" ref={bar}>
      {menus.map((menu) => (
        <div className="menu" key={menu.title}>
          <button type="button" className="menu-title" aria-expanded={open === menu.title}
            onClick={() => setOpen(open === menu.title ? null : menu.title)}>
            {menu.title}
          </button>
          {open === menu.title && (
            <ul>
              {menu.items.map((item) => ('heading' in item ? (
                <li className="menu-heading" key={item.heading}>{item.heading}</li>
              ) : (
                <li key={item.label}>
                  <button type="button" disabled={item.disabled} aria-pressed={item.checked}
                    onClick={() => {
                      setOpen(null)
                      item.run()
                    }}>
                    {item.label}
                  </button>
                </li>
              )))}
            </ul>
          )}
        </div>
      ))}
      <dialog ref={about} aria-labelledby="about-title">
        <h2 id="about-title">Image Describer</h2>
        <p>
          Image Describer describes a picture in words, reads the description aloud, and keeps your saved
          descriptions in your account. CSC 311 capstone project.
        </p>
        <form method="dialog">
          <button type="submit">Close</button>
        </form>
      </dialog>
    </nav>
  )
}
