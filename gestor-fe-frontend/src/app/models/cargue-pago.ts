export interface CarguePago {
  id: number;
  nombreArchivo: string;
  estado: 'PROCESANDO' | 'EXITO' | 'PARCIAL' | 'ERROR' | string;
  totalArchivos?: number;
  soportesCargados?: number;
  cantidadErrores?: number;
  usuario?: string;
  jobExecutionId?: number | null;
  createdAt?: Date | string;
  deletedAt?: Date | string | null;
}
