import { createContext } from 'react'
import type { Session } from '../types/auth.ts'

export type SessionStatus = 'loading' | 'ready' | 'error'

export type SessionContextValue = {
  status: SessionStatus
  session: Session | null
  setSession: (session: Session | null) => void
}

export const SessionContext = createContext<SessionContextValue | null>(null)
