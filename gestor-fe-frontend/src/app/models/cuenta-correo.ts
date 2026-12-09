import { Global } from './global';

export class CuentaCorreo extends Global {
  nit!: string;
  correo!: string;
  proveedor!: string;
  hostImap!: string;
  puertoImap!: number;
  usarSsl!: boolean;
  hostSmtp!: string;
  puertoSmtp!: number;
  usuarioCorreo!: string;
  password?: string;
  tienePassword?: boolean;
  carpetaEntrada?: string;
  carpetaProcesados?: string;
  carpetaError?: string;
  filtroAsunto?: string;
  filtroRemitente?: string;
  soloNoLeidos?: boolean;
  responderErrores?: boolean;
  codigoMovimiento?: string;
  fechaInicioLectura?: string;
  frecuenciaMinutos?: number;
  ultimaEjecucion?: string;
  ultimoEstado?: string;
  ultimoMensaje?: string;
}
