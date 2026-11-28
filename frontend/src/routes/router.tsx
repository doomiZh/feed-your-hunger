import { createBrowserRouter } from 'react-router'
import HomePage from '../pages/HomePage.tsx'

const router = createBrowserRouter([{ path: '/', element: <HomePage /> }])

export default router
