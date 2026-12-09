import { useState } from 'react'
import { RULES } from '../passwordRules'

/** A password box with the show-password tick and the live checklist of the password rules. */
export default function NewPasswordField({ id, label, value, onChange }: {
  id: string
  label: string
  value: string
  onChange: (value: string) => void
}) {
  const [show, setShow] = useState(false)
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <input id={id} type={show ? 'text' : 'password'} required autoComplete="new-password"
        value={value} onChange={(event) => onChange(event.target.value)} />
      <label className="check">
        <input type="checkbox" checked={show} onChange={(event) => setShow(event.target.checked)} />
        Show password
      </label>
      {value && (
        <ul className="reqs" aria-live="polite">
          {RULES.map((rule) => {
            const met = rule.met(value)
            return (
              <li key={rule.label} className={met ? 'met' : ''}>
                <span aria-hidden="true">{met ? '✓' : '✗'}</span>
                {rule.label}
                <strong>{met ? 'Done' : 'Still needed'}</strong>
              </li>
            )
          })}
        </ul>
      )}
    </div>
  )
}
