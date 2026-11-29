import { useContext } from 'react'
import { SessionContext } from '../context/SessionContext.ts'

export function useSession() {
  const context = useContext(SessionContext)
  if (context === null) {
    throw new Error('useSession debe usarse dentro de SessionProvider')
  }
  return context
}
