/** One place for talking to Spring Boot: adds the CSRF header and turns failures into ApiError. */

export class ApiError extends Error {
  status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

export function csrfToken(cookies: string): string | undefined {
  const match = cookies.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/)
  return match ? decodeURIComponent(match[1]) : undefined
}

export async function api<T = void>(path: string, init: RequestInit = {}): Promise<T> {
  let response: Response
  try {
    const changesData = (init.method ?? 'GET') !== 'GET'
    // Any request makes the server send the token cookie, so fetch once if there is none yet.
    if (changesData && !csrfToken(document.cookie)) {
      await fetch('/api/analyze/progress')
    }
    const headers = new Headers(init.headers)
    const token = csrfToken(document.cookie)
    if (token) headers.set('X-XSRF-TOKEN', token)
    response = await fetch(path, { ...init, headers })
  } catch {
    throw new ApiError(0, 'Could not connect to the Image Describer server.')
  }

  const text = await response.text()
  const body = parse(text)
  if (!response.ok) {
    throw new ApiError(response.status, body?.error ?? `The server answered with HTTP ${response.status}.`)
  }
  return body as T
}

function parse(text: string) {
  try {
    return text ? JSON.parse(text) : undefined
  } catch {
    return undefined
  }
}

export interface SavedDescription {
  id: number
  fileName: string
  description: string
  createdAt: string
}

export interface Analysis {
  description: string
  status: string
  note: string
  imageHash: string
}
