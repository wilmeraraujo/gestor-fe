import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CommonService } from './common.service';
import { CuentaCorreo } from '../models/cuenta-correo';
import { BEADMIN, BECORE } from '../config/app';

@Injectable({
  providedIn: 'root'
})
export class CuentaCorreoService extends CommonService<CuentaCorreo> {

  protected override endPointBase = BEADMIN + '/api/v1/admin/cuenta-correo';
  private coreMailEndPoint = BECORE + '/api/v1/cargue/correo';

  constructor(http: HttpClient) {
    super(http);
  }

  public probarConexion(id: number): Observable<any> {
    return this.http.post<any>(`${this.endPointBase}/${id}/probar-conexion`, {});
  }

  public sincronizar(
    id: number,
    payload: { fechaDesde?: string | null; fechaHasta?: string | null; forzarReproceso?: boolean }
  ): Observable<any> {
    return this.http.post<any>(`${this.coreMailEndPoint}/${id}/sincronizar`, payload);
  }

  public listarHistorial(id: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.coreMailEndPoint}/${id}/historial`);
  }

  public listarHistorialPaginado(id: number, filtros: any, page: number, size: number): Observable<any> {
    let params = new HttpParams()
      .set('page', String(page))
      .set('size', String(size));

    if (filtros) {
      Object.keys(filtros).forEach(key => {
        const val = filtros[key];
        if (val !== null && val !== undefined && String(val).trim() !== '') {
          params = params.set(key, String(val).trim());
        }
      });
    }

    return this.http.get<any>(`${this.coreMailEndPoint}/${id}/historial/paginable`, { params });
  }
}
