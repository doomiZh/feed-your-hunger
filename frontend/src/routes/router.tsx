import { createBrowserRouter } from 'react-router'
import AdminShopsPage from '../pages/AdminShopsPage.tsx'
import HomePage from '../pages/HomePage.tsx'
import LoginPage from '../pages/LoginPage.tsx'
import RegisterPage from '../pages/RegisterPage.tsx'
import ShopInventoryPage from '../pages/ShopInventoryPage.tsx'
import ProtectedRoute from './ProtectedRoute.tsx'
import RootLayout from './RootLayout.tsx'

const router = createBrowserRouter([
  {
    element: <RootLayout />,
    children: [
      { path: '/', element: <HomePage /> },
      { path: '/login', element: <LoginPage /> },
      { path: '/register', element: <RegisterPage /> },
      {
        element: <ProtectedRoute allowedRoles={['COMERCIO']} />,
        children: [{ path: '/shop/inventory', element: <ShopInventoryPage /> }],
      },
      {
        element: <ProtectedRoute allowedRoles={['ADMINISTRADOR']} />,
        children: [{ path: '/admin/shops', element: <AdminShopsPage /> }],
      },
    ],
  },
])

export default router
