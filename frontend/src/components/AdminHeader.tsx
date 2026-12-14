import AppHeader from './AppHeader.tsx'

export default function AdminHeader() {
  return (
    <AppHeader
      homePath="/admin/shops"
      navLabel="Administración"
      links={[{ to: '/admin/shops', label: 'Comercios' }]}
    />
  )
}
