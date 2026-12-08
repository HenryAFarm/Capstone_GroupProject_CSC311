// Sentence breaks, except those inside “ ”: words found in a picture stay in one piece.
const OUTSIDE_QUOTES = /(?<=[.!?])\s+(?![^“”]*”)/

/** Shows a short summary first; the remaining sentences wait behind "Show more detail". */
export function splitDescription(full: string) {
  const summary: string[] = []
  const extra: string[] = []
  for (const sentence of full.trim().split(OUTSIDE_QUOTES)) {
    const isSummary = summary.length === 0 || sentence.startsWith('The scene may include')
    ;(isSummary ? summary : extra).push(sentence)
  }
  return { summary: summary.join(' '), extra }
}

export function sentences(text: string) {
  return text.trim().split(/(?<=[.!?])\s+/)
}
