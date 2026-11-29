import { Outlet } from 'react-router'
import SessionExpiryGuard from '../components/SessionExpiryGuard.tsx'

export default function RootLayout() {
  return (
    <>
      <Outlet />
      <SessionExpiryGuard />
    </>
  )
}
