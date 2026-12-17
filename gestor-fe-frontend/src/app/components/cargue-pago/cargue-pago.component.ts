import { Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatDialog } from '@angular/material/dialog';
import { Subscription } from 'rxjs';

import { DataTableComponent } from '../../shared/components/data-table/data-table.component';
import { CommonListarComponent } from '../common-listar.component';
import { CarguePago } from '../../models/cargue-pago';
import { CarguePagoService } from '../../services/cargue-pago.service';
import { AlertService } from '../../services/alert.service';
import { LoginService } from '../../services/login.service';
import { CarguePagoModalComponent } from './cargue-pago-modal/cargue-pago-modal.component';

@Component({
  selector: 'app-cargue-pago',
  standalone: true,
  imports: [CommonModule, DataTableComponent],
  templateUrl: './cargue-pago.component.html',
  styleUrl: './cargue-pago.component.css'
})
export class CarguePagoComponent extends CommonListarComponent<CarguePago, CarguePagoService> implements OnInit, OnDestroy {

  override titulo = 'Cargue masivo de soportes TB / CP';
  textoBotonAgregar = 'Cargar ZIP TB/CP';
  tooltipAgregar = 'Subir o arrastrar archivo .zip con soportes TB y CP';

  usuarioActivo: string = '';
  rolesUsuario: string[] = [];
  puedeEliminar: boolean = false;

  private sseSubscription?: Subscription;

  columnas = [
    { field: 'id', header: 'ID', filtrable: false },
    { field: 'nombreArchivo', header: 'Archivo ZIP', filtrable: true },
    { field: 'soportesCargados', header: 'Soportes Cargados', filtrable: true },
    { field: 'cantidadErrores', header: 'Cantidad Errores', filtrable: true },
    { field: 'estadoNombre', header: 'Estado', filtrable: true },
    { field: 'usuario', header: 'Usuario', filtrable: true },
    { field: 'createdAt', header: 'Fecha de Creación', filtrable: true }
  ];

  constructor(
    service: CarguePagoService,
    private alertService: AlertService,
    private loginService: LoginService,
    private dialog: MatDialog
  ) {
    super(service);
  }

  ngOnInit(): void {
    this.usuarioActivo = this.loginService.getUserName();
    this.rolesUsuario = this.loginService.getUserRoles() || [];
    this.puedeEliminar = this.loginService.isAdmin || this.loginService.isGAdmin || this.loginService.isGCargue || this.loginService.isGFaseCuatro;

    this.calcularRangos();
    this.iniciarSuscripcionSSE();
  }

  override ngOnDestroy(): void {
    super.ngOnDestroy();
    if (this.sseSubscription) {
      this.sseSubscription.unsubscribe();
    }
  }

  private iniciarSuscripcionSSE(): void {
    if (!this.usuarioActivo) return;

    this.sseSubscription = this.service.conectarSSE(this.usuarioActivo).subscribe({
      next: () => {
        this.calcularRangos();
      },
      error: (err) => console.error('Error en conexión SSE TB/CP:', err)
    });
  }

  private procesarEstados(cargues: CarguePago[]): any[] {
    return (cargues || []).map(c => {
      const estado = (c.estado || 'PROCESANDO').toUpperCase();
      return {
        ...c,
        soportesCargados: c.soportesCargados ?? 0,
        cantidadErrores: c.cantidadErrores ?? 0,
        estadoNombre: estado,
        exiteError: estado === 'ERROR' || estado === 'PARCIAL'
      };
    });
  }

  override calcularRangos(): void {
    this.usuarioActivo = this.loginService.getUserName();

    this.service.getPaginableActivosConRoles(
      this.paginaActual.toString(),
      this.totalPorPagina.toString(),
      this.usuarioActivo,
      this.rolesUsuario
    ).subscribe({
      next: (res: any) => {
        this.lista = this.procesarEstados(res.content || []);
        this.totalRegistros = res.totalElements || 0;
      },
      error: (err) => console.error('Error al consultar historial de cargues TB/CP:', err)
    });
  }

  abrirModalCargue(): void {
    const dialogRef = this.dialog.open(CarguePagoModalComponent, {
      width: '620px',
      maxWidth: '95vw',
      disableClose: true,
      data: {
        usuario: this.usuarioActivo || 'SISTEMA'
      }
    });

    dialogRef.afterClosed().subscribe((cargueCreado: CarguePago | null) => {
      if (cargueCreado) {
        const nuevaLista = [cargueCreado, ...this.lista.filter(x => x.id !== cargueCreado.id)];
        this.lista = this.procesarEstados(nuevaLista);
        this.totalRegistros = Math.max(this.totalRegistros + 1, this.lista.length);
        this.alertService.toastInfo('Cargue iniciado en segundo plano...');
        this.calcularRangos();
        setTimeout(() => this.calcularRangos(), 1800);
        setTimeout(() => this.calcularRangos(), 4000);
      }
    });
  }

  descargarExcelResumen(row: CarguePago): void {
    if (!row?.id) return;

    this.alertService.cargando('Generando archivo Excel resumen del cargue...', 'Un momento por favor');

    this.service.descargarExcelResumen(row.id).subscribe({
      next: (blob: Blob) => {
        this.alertService.cerrar();
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `resumen_cargue_tb_cp_${row.id}.xlsx`;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        window.URL.revokeObjectURL(url);
      },
      error: (err) => {
        console.error('Error descargando resumen Excel TB/CP:', err);
        this.alertService.error('No fue posible generar el Excel resumen del cargue seleccionado.');
      }
    });
  }

  buscar(texto: string): void {
    if (!texto || texto.trim() === '') {
      this.calcularRangos();
      return;
    }

    this.service.buscar(texto).subscribe({
      next: (res) => {
        this.lista = this.procesarEstados(res || []);
        this.totalRegistros = (res || []).length;
      },
      error: (err) => console.error('Error al buscar cargues TB/CP:', err)
    });
  }

  deletedAt(row: CarguePago): void {
    if (!row?.id) return;

    this.alertService.confirmar(
      `¿Desea eliminar el registro de cargue TB/CP #${row.id} (${row.nombreArchivo})?`,
      '¿Eliminar Registro?',
      'Sí, eliminar'
    ).then(result => {
      if (result.isConfirmed) {
        this.service.deletedAt(row.id).subscribe({
          next: () => {
            this.alertService.toastExito('Registro de cargue eliminado');
            this.calcularRangos();
          },
          error: (err) => {
            console.error('Error al eliminar cargue TB/CP:', err);
            this.alertService.error('No se pudo eliminar el registro seleccionado.');
          }
        });
      }
    });
  }
}
