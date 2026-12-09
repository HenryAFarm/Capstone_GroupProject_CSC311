// The server checks the same rules (PasswordRequirements.java); this is the live checklist.
export const RULES = [
  { label: 'At least 8 characters', met: (value: string) => value.length >= 8 },
  { label: 'At least one capital letter', met: (value: string) => /[A-Z]/.test(value) },
  { label: 'At least one symbol, like ! or ?', met: (value: string) => /[^A-Za-z0-9\s]/.test(value) },
]
