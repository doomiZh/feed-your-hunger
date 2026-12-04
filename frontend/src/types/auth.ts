export type Role = 'CLIENTE' | 'COMERCIO' | 'ADMINISTRADOR'

export type ShopStatus = 'ACTIVO' | 'SUSPENDIDO' | 'BAJA'

export type Session = {
  correo: string
  rol: Role
  estadoComercio: ShopStatus | null
  inactividadMaxSegundos: number
}

export type RegisterData = {
  nombre: string
  correo: string
  contrasena: string
  consentimiento: boolean
  nacionalidadPais?: string
  residenciaPais?: string
  residenciaMunicipioId?: number
}
