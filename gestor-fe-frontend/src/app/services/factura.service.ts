import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import { CommonService } from './common.service';
import { Factura } from '../models/factura';
import { BECORE } from '../config/app';

@Injectable({
  providedIn: 'root'
})
export class FacturaService extends CommonService<Factura> {

  protected override endPointBase = BECORE + '/api/v1/factura';

  constructor(http: HttpClient) {
    super(http);
  }

  /**
   * 📋 1. Consulta para el PRESTADOR por su NIT
   */
  public getByNit(nit: string, page: number = 0, size: number = 10): Observable<any> {
    const params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    return this.http.get<any>(`${this.endPointBase}/prestador/${nit}`, { params });
  }

  /**
   * 📋 2. Consulta para FASE 1 (Gestión)
   */
  public getFase1(page: number = 0, size: number = 10): Observable<any> {
    const params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    return this.http.get<any>(`${this.endPointBase}/fase/1`, { params });
  }

  /**
   * 📋 3. Consulta para FASES ACTIVAS (Fases 2, 3 y 4)
   */
  public getFaseActiva(faseId: number, page: number = 0, size: number = 10): Observable<any> {
    const params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    return this.http.get<any>(`${this.endPointBase}/fase/${faseId}`, { params });
  }

  /**
   * 📋 4. Consulta para FASE 5 (Seguimiento de Facturas)
   */
  public getSeguimiento(page: number = 0, size: number = 10): Observable<any> {
    const params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    return this.http.get<any>(`${this.endPointBase}/seguimiento`, { params });
  }

  /**
   * 🔍 5. BÚSQUEDA DINÁMICA CRITERIA (Envía el DTO de filtros por BODY)
   */
  public buscarConCriteria(filtro: any, page: number = 0, size: number = 10): Observable<any> {
    const params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    return this.http.post<any>(`${this.endPointBase}/buscar-criteria`, filtro || {}, { params });
  }

  /**
   * 📊 6. TRAZABILIDAD Y SEGUIMIENTO SEGÚN ROLES
   * - Para el Prestador: Restringe automáticamente por su NIT.
   * - Para Gestores / Admin: Permite consulta global con Criteria.
   */
  public buscarTrazabilidadSegunRol(
    nitPrestador?: string,
    roles: string[] = [],
    filtro?: any,
    page: number = 0,
    size: number = 10
  ): Observable<any> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());

    if (nitPrestador) {
      params = params.set('nitPrestador', nitPrestador);
    }

    if (roles && roles.length > 0) {
      roles.forEach(rol => {
        params = params.append('roles', rol);
      });
    }

    return this.http.post<any>(`${this.endPointBase}/trazabilidad/buscar`, filtro || {}, { params });
  }

  /**
   * ⚙️ 7. MÉTODO UNIFICADO DE TRANSICIÓN DE FASE (JSON / DTO)
   */
  public procesarTransicionFase(id: number, faseId: number, dto: any): Observable<Factura> {
    return this.http.put<Factura>(
      `${this.endPointBase}/${id}/procesar-fase/${faseId}`,
      dto,
      { headers: this.cabeceras }
    );
  }

  /**
   * 🏦 8. MÉTODO DE CAUSACIÓN MULTIPART (FASE 2)
   * ⚡ Se agrega el parámetro 'usuario' para registrar la auditoría
   */
  public procesarCausacionFase2(
    id: number,
    codigoTipoRegistroContable: string | number,
    numeroCausacion: string,
    usuario?: string,
    archivo?: any
  ): Observable<Factura> {
    const formData = new FormData();
    const codigoStr = codigoTipoRegistroContable ? codigoTipoRegistroContable.toString() : '';
    formData.append('codigoTipoRegistroContable', codigoStr);
    formData.append('tipoRegistroContableId', codigoStr);
    formData.append('numeroCausacion', numeroCausacion || '');

    // 👈 Adjunta el usuario al FormData
    if (usuario) {
      formData.append('usuario', usuario);
    }

    if (archivo && (archivo instanceof File || archivo instanceof Blob)) {
      const nombreArchivo = (archivo as File).name || 'soporte_causacion.pdf';
      formData.append('archivo', archivo, nombreArchivo);
    }

    return this.http.post<Factura>(`${this.endPointBase}/${id}/causacion`, formData);
  }

  /**
   * 💸 9. MÉTODO DE PAGO MULTIPART (FASE 4 - TESORERÍA)
   * ⚡ Se agrega el parámetro 'usuario' para registrar la auditoría
   */
  public procesarPagoFase4(
    id: number,
    codigoTipoRegistroContable?: string | number,
    numeroCausacion?: string,
    usuario?: string,
    soporteTb?: any,
    comprobantePago?: any
  ): Observable<Factura> {
    const formData = new FormData();
    const codigoStr = codigoTipoRegistroContable ? codigoTipoRegistroContable.toString() : '';
    formData.append('codigoTipoRegistroContable', codigoStr);
    formData.append('tipoRegistroContableId', codigoStr);
    formData.append('numeroCausacion', numeroCausacion || '');

    // 👈 Adjunta el usuario al FormData
    if (usuario) {
      formData.append('usuario', usuario);
    }

    if (soporteTb && (soporteTb instanceof File || soporteTb instanceof Blob)) {
      formData.append('soporteTb', soporteTb, (soporteTb as File).name || 'documento_tb.pdf');
    }

    if (comprobantePago && (comprobantePago instanceof File || comprobantePago instanceof Blob)) {
      formData.append('comprobantePago', comprobantePago, (comprobantePago as File).name || 'comprobante_pago.pdf');
    }

    return this.http.post<Factura>(`${this.endPointBase}/${id}/pago`, formData);
  }

  /**
   * 📊 10. EXPORTACIÓN A EXCEL DE TRAZABILIDAD / FACTURAS
   */
  public exportarTrazabilidadExcel(
    nitPrestador?: string,
    roles: string[] = [],
    filtro?: any
  ): Observable<Blob> {
    let params = new HttpParams();

    if (nitPrestador) {
      params = params.set('nitPrestador', nitPrestador);
    }

    if (roles && roles.length > 0) {
      roles.forEach(rol => {
        params = params.append('roles', rol);
      });
    }

    return this.http.post(
      `${this.endPointBase}/trazabilidad/exportar-excel`,
      filtro || {},
      {
        params,
        responseType: 'blob'
      }
    );
  }

  /**
   * 🛒 11. OBTENER ÍTEMS / LÍNEAS DE DETALLE DE LA FACTURA
   */
  public obtenerItems(facturaId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.endPointBase}/${facturaId}/items`);
  }

  /**
   * 🏛️ 12. EXPORTACIÓN DE FORMATOS DIAN (INFORMACIÓN EXÓGENA)
   */
  public exportarFormatoExogenaExcel(
    formato: '1001' | '1003' | '1005' | '1006' | '1007' | 'consolidado',
    nitPrestador?: string,
    roles: string[] = [],
    anioGravable?: number,
    filtro?: any
  ): Observable<Blob> {
    let endpoint = 'formato-1001-excel';
    if (formato === '1003') endpoint = 'formato-1003-excel';
    else if (formato === '1005') endpoint = 'formato-1005-excel';
    else if (formato === '1006') endpoint = 'formato-1006-excel';
    else if (formato === '1007') endpoint = 'formato-1007-excel';
    else if (formato === 'consolidado') endpoint = 'formatos-exogena-consolidado-excel';

    let params = new HttpParams();

    if (nitPrestador) {
      params = params.set('nitPrestador', nitPrestador);
    }

    if (anioGravable) {
      params = params.set('anioGravable', anioGravable.toString());
    }

    if (roles && roles.length > 0) {
      roles.forEach(rol => {
        params = params.append('roles', rol);
      });
    }

    return this.http.post(
      `${this.endPointBase}/reportes/${endpoint}`,
      filtro || {},
      {
        params,
        responseType: 'blob'
      }
    );
  }

  public exportarFormato1001Excel(
    nitPrestador?: string,
    roles: string[] = [],
    anioGravable?: number,
    filtro?: any
  ): Observable<Blob> {
    return this.exportarFormatoExogenaExcel('1001', nitPrestador, roles, anioGravable, filtro);
  }

  public exportarFormato1003Excel(
    nitPrestador?: string,
    roles: string[] = [],
    anioGravable?: number,
    filtro?: any
  ): Observable<Blob> {
    return this.exportarFormatoExogenaExcel('1003', nitPrestador, roles, anioGravable, filtro);
  }

  public exportarFormato1005Excel(
    nitPrestador?: string,
    roles: string[] = [],
    anioGravable?: number,
    filtro?: any
  ): Observable<Blob> {
    return this.exportarFormatoExogenaExcel('1005', nitPrestador, roles, anioGravable, filtro);
  }

  public exportarFormato1006Excel(
    nitPrestador?: string,
    roles: string[] = [],
    anioGravable?: number,
    filtro?: any
  ): Observable<Blob> {
    return this.exportarFormatoExogenaExcel('1006', nitPrestador, roles, anioGravable, filtro);
  }

  public exportarFormato1007Excel(
    nitPrestador?: string,
    roles: string[] = [],
    anioGravable?: number,
    filtro?: any
  ): Observable<Blob> {
    return this.exportarFormatoExogenaExcel('1007', nitPrestador, roles, anioGravable, filtro);
  }

  public exportarFormatosExogenaConsolidadoExcel(
    nitPrestador?: string,
    roles: string[] = [],
    anioGravable?: number,
    filtro?: any
  ): Observable<Blob> {
    return this.exportarFormatoExogenaExcel('consolidado', nitPrestador, roles, anioGravable, filtro);
  }

  /**
   * 🏷️ 12. ASIGNAR CONCEPTO A LA FACTURA
   */
  public asignarConcepto(facturaId: number, codigoConcepto: string, usuario?: string): Observable<Factura> {
    return this.http.put<Factura>(
      `${this.endPointBase}/${facturaId}/concepto`,
      { codigoConcepto, usuario },
      { headers: this.cabeceras }
    );
  }

  public listarCentrosCosto(facturaId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.endPointBase}/${facturaId}/centros-costo`);
  }

  public asignarCentrosCosto(
    facturaId: number,
    payload: { usuario: string; asignaciones: any[] }
  ): Observable<Factura> {
    return this.http.put<Factura>(
      `${this.endPointBase}/${facturaId}/centros-costo`,
      payload,
      { headers: this.cabeceras }
    );
  }

  public actualizarPila(
    facturaId: number,
    payload: { pila?: string | null; anioMesPila?: string | null; usuario: string }
  ): Observable<Factura> {
    return this.http.put<Factura>(
      `${this.endPointBase}/${facturaId}/pila`,
      payload,
      { headers: this.cabeceras }
    );
  }
}
