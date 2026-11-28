const PROGRAM_COOKIE_KEY = 'dailytrip-program-id'
const DEFAULT_MAX_AGE_SECONDS = 60 * 60 * 24 * 30 //30j

const buildCookieString = (value: string, maxAgeSeconds = DEFAULT_MAX_AGE_SECONDS) => {
  return `${PROGRAM_COOKIE_KEY}=${value}; Max-Age=${maxAgeSeconds}; Path=/`
}

const getCookieDocument = (): Document | null => {
  return 'document' in globalThis ? (globalThis.document as Document | undefined) ?? null : null
}

export const getProgramIdFromCookie = (): number | null => {
  const cookieDocument = getCookieDocument()
  if (!cookieDocument) {
    return null
  }

  const cookies = cookieDocument.cookie.split(';').map(cookie => cookie.trim())
  const target = cookies.find(cookie => cookie.startsWith(`${PROGRAM_COOKIE_KEY}=`))
  if (!target) {
    return null
  }

  const [, value] = target.split('=')
  const parsed = Number(value)
  return Number.isNaN(parsed) ? null : parsed
}

export const setProgramIdCookie = (programId: number) => {
  const cookieDocument = getCookieDocument()
  if (!cookieDocument) {
    return
  }
  cookieDocument.cookie = buildCookieString(programId.toString())
}

export const clearProgramIdCookie = () => {
  const cookieDocument = getCookieDocument()
  if (!cookieDocument) {
    return
  }
  cookieDocument.cookie = buildCookieString('', 0)
}

