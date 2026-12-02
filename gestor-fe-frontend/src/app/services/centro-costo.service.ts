import { Injectable } from '@angular/core';
import { CommonService } from './common.service';
import { CentroCosto } from '../models/centro-costo';
import { BEADMIN } from '../config/app';
import { HttpClient } from '@angular/common/http';

@Injectable({
  providedIn: 'root'
})
export class CentroCostoService extends CommonService<CentroCosto> {

  protected override endPointBase = BEADMIN + '/api/v1/admin/centro-costo';

  constructor(http: HttpClient) {
    super(http);
  }
}
