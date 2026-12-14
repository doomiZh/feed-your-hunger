import AppHeader from './AppHeader.tsx'

type ShopHeaderProps = {
  shopName?: string | null
}

export default function ShopHeader({ shopName }: ShopHeaderProps) {
  return (
    <AppHeader
      homePath="/shop/inventory"
      navLabel="Comercio"
      links={[{ to: '/shop/inventory', label: 'Inventario' }]}
      accountName={shopName}
      expandFrom="tablet"
    />
  )
}
