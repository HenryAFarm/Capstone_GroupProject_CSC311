/** Shows a short summary first; the remaining sentences wait behind "Show more detail". */
export function splitDescription(full: string) {
  const summary: string[] = []
  const extra: string[] = []
  for (const sentence of sentences(full)) {
    const isSummary = summary.length === 0 || sentence.startsWith('The scene may include')
    ;(isSummary ? summary : extra).push(sentence)
  }
  return { summary: summary.join(' '), extra }
}

export function sentences(text: string) {
  return text.trim().split(/(?<=[.!?])\s+/)
}
