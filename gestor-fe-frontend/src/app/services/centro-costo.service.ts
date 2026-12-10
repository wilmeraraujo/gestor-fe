import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CommonService } from './common.service';
import { CentroCosto } from '../models/centro-costo';
import { BEADMIN } from '../config/app';

@Injectable({
  providedIn: 'root'
})
export class CentroCostoService extends CommonService<CentroCosto> {

  protected override endPointBase = BEADMIN + '/api/v1/admin/centro-costo';

  constructor(http: HttpClient) {
    super(http);
  }

  public listarActivos(): Observable<CentroCosto[]> {
    return this.http.get<CentroCosto[]>(`${this.endPointBase}/activos`);
  }

  public listarPorNit(nit: string): Observable<CentroCosto[]> {
    return this.http.get<CentroCosto[]>(`${this.endPointBase}/nit/${encodeURIComponent(nit)}`);
  }
}
