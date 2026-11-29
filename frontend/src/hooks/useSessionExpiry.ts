import { useCallback, useEffect, useState } from 'react'
import type { SessionExpiryStatus } from '../components/SessionExpiryDialog.tsx'
import { ApiError } from '../services/apiClient.ts'
import { renewSession } from '../services/authService.ts'
import type { Session } from '../types/auth.ts'
import { useSession } from './useSession.ts'

const WARNING_SECONDS = 60
const TICK_MS = 1000

type RenewState = 'idle' | 'renewing' | 'error'

type Timer = {
  session: Session
  deadline: number
  renewState: RenewState
}

type SessionExpiry = {
  status: 'hidden' | SessionExpiryStatus
  secondsLeft: number
  renew: () => Promise<void>
}

export function useSessionExpiry(): SessionExpiry {
  const { session } = useSession()
  const [timer, setTimer] = useState<Timer | null>(null)
  const [now, setNow] = useState(0)

  useEffect(() => {
    if (session === null) {
      return
    }
    const start = Date.now()
    const intervalId = setInterval(() => {
      setNow(Date.now())
      setTimer((previous) =>
        previous?.session === session
          ? previous
          : {
              session,
              deadline: start + session.inactividadMaxSegundos * 1000,
              renewState: 'idle',
            },
      )
    }, TICK_MS)
    return () => clearInterval(intervalId)
  }, [session])

  const renew = useCallback(async () => {
    if (session === null) {
      return
    }
    setTimer((previous) =>
      previous ? { ...previous, renewState: 'renewing' } : previous,
    )
    try {
      await renewSession()
      const renewedAt = Date.now()
      setNow(renewedAt)
      setTimer((previous) =>
        previous
          ? {
              ...previous,
              deadline: renewedAt + session.inactividadMaxSegundos * 1000,
              renewState: 'idle',
            }
          : previous,
      )
    } catch (error) {
      if (error instanceof ApiError && error.status === 401) {
        const expiredAt = Date.now()
        setNow(expiredAt)
        setTimer((previous) =>
          previous
            ? { ...previous, deadline: expiredAt, renewState: 'idle' }
            : previous,
        )
        return
      }
      setTimer((previous) =>
        previous ? { ...previous, renewState: 'error' } : previous,
      )
    }
  }, [session])

  if (timer === null || timer.session !== session) {
    return { status: 'hidden', secondsLeft: 0, renew }
  }

  const secondsLeft = Math.floor((timer.deadline - now) / 1000)

  if (secondsLeft <= 0) {
    return { status: 'expired', secondsLeft: 0, renew }
  }
  if (secondsLeft >= WARNING_SECONDS) {
    return { status: 'hidden', secondsLeft, renew }
  }
  if (timer.renewState === 'renewing') {
    return { status: 'renewing', secondsLeft, renew }
  }
  if (timer.renewState === 'error') {
    return { status: 'error', secondsLeft, renew }
  }
  return { status: 'countdown', secondsLeft, renew }
}
