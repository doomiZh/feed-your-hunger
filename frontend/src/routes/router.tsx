import { createBrowserRouter } from 'react-router'
import AdminShopCreatePage from '../pages/AdminShopCreatePage.tsx'
import AdminShopEditPage from '../pages/AdminShopEditPage.tsx'
import AdminShopsPage from '../pages/AdminShopsPage.tsx'
import CatalogPage from '../pages/CatalogPage.tsx'
import IngredientMapPage from '../pages/IngredientMapPage.tsx'
import LoginPage from '../pages/LoginPage.tsx'
import OfferDetailPage from '../pages/OfferDetailPage.tsx'
import OffersPage from '../pages/OffersPage.tsx'
import RecipeDetailPage from '../pages/RecipeDetailPage.tsx'
import RegisterPage from '../pages/RegisterPage.tsx'
import ShopInventoryPage from '../pages/ShopInventoryPage.tsx'
import ProtectedRoute from './ProtectedRoute.tsx'
import RootLayout from './RootLayout.tsx'

const router = createBrowserRouter([
  {
    element: <RootLayout />,
    children: [
      { path: '/', element: <CatalogPage /> },
      { path: '/recipes/:id', element: <RecipeDetailPage /> },
      { path: '/recipes/:id/map', element: <IngredientMapPage /> },
      { path: '/offers', element: <OffersPage /> },
      { path: '/offers/:id', element: <OfferDetailPage /> },
      { path: '/login', element: <LoginPage /> },
      { path: '/register', element: <RegisterPage /> },
      {
        element: <ProtectedRoute allowedRoles={['COMERCIO']} />,
        children: [{ path: '/shop/inventory', element: <ShopInventoryPage /> }],
      },
      {
        element: <ProtectedRoute allowedRoles={['ADMINISTRADOR']} />,
        children: [
          { path: '/admin/shops', element: <AdminShopsPage /> },
          { path: '/admin/shops/new', element: <AdminShopCreatePage /> },
          { path: '/admin/shops/:id', element: <AdminShopEditPage /> },
        ],
      },
    ],
  },
])

export default router
