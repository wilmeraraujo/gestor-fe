import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { BECORE } from '../config/app';
import { CarguePago } from '../models/cargue-pago';
import { CommonService } from './common.service';

@Injectable({
  providedIn: 'root'
})
export class CarguePagoService extends CommonService<CarguePago> {

  protected override endPointBase = BECORE + '/api/v1/cargue-pago';

  constructor(http: HttpClient) {
    super(http);
  }

  public getPaginableActivosConRoles(page: string, size: string, usuario: string, roles: string[]): Observable<any> {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size)
      .set('usuario', usuario);

    if (roles && roles.length > 0) {
      roles.forEach(rol => {
        params = params.append('roles', rol);
      });
    }

    return this.http.get<any>(`${this.endPointBase}/paginable/activos`, { params });
  }

  public cargarZip(file: File, usuario: string): Observable<CarguePago> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('usuario', usuario);
    return this.http.post<CarguePago>(`${this.endPointBase}/procesar-zip`, formData);
  }

  public descargarExcelResumen(carguePagoId: number): Observable<Blob> {
    return this.http.get(`${this.endPointBase}/${carguePagoId}/excel`, { responseType: 'blob' });
  }

  public conectarSSE(usuario: string): Observable<any> {
    return new Observable(observer => {
      const eventSource = new EventSource(`${this.endPointBase}/sse/subscribir/${encodeURIComponent(usuario)}`);

      eventSource.addEventListener('FIN_CARGUE_TB_CP', (event: any) => {
        try {
          observer.next(JSON.parse(event.data));
        } catch {
          observer.next({});
        }
      });

      eventSource.onerror = (error) => {
        console.warn('⚠️ Conexión SSE TB/CP interrumpida:', error);
      };

      return () => {
        eventSource.close();
      };
    });
  }
}
