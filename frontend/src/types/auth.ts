export type Role = 'CLIENTE' | 'COMERCIO' | 'ADMINISTRADOR'

export type ShopStatus = 'ACTIVO' | 'SUSPENDIDO' | 'BAJA'

export type Session = {
  correo: string
  rol: Role
  estadoComercio: ShopStatus | null
  inactividadMaxSegundos: number
}
