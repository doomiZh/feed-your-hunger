import { useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { getCurrentSession } from '../services/authService.ts'
import type { Session } from '../types/auth.ts'
import { SessionContext } from './SessionContext.ts'
import type { SessionContextValue, SessionStatus } from './SessionContext.ts'

type SessionProviderProps = {
  children: ReactNode
}

export function SessionProvider({ children }: SessionProviderProps) {
  const [status, setStatus] = useState<SessionStatus>('loading')
  const [session, setSession] = useState<Session | null>(null)

  useEffect(() => {
    let cancelled = false

    getCurrentSession()
      .then((current) => {
        if (cancelled) return
        setSession(current)
        setStatus('ready')
      })
      .catch(() => {
        if (cancelled) return
        setStatus('error')
      })

    return () => {
      cancelled = true
    }
  }, [])

  const value = useMemo<SessionContextValue>(
    () => ({ status, session, setSession }),
    [status, session],
  )

  return <SessionContext value={value}>{children}</SessionContext>
}
