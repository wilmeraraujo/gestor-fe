import { CommonModule } from '@angular/common';
import { Component, Inject, OnInit } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { PageEvent } from '@angular/material/paginator';

import { DataTableComponent } from '../../../../shared/components/data-table/data-table.component';
import { CuentaCorreoService } from '../../../../services/cuenta-correo.service';
import { CuentaCorreo } from '../../../../models/cuenta-correo';

@Component({
  selector: 'app-historial-correo-modal',
  standalone: true,
  imports: [
    CommonModule,
    MatDialogModule,
    MatButtonModule,
    MatIconModule,
    DataTableComponent
  ],
  templateUrl: './historial-correo-modal.component.html',
  styleUrl: './historial-correo-modal.component.css'
})
export class HistorialCorreoModalComponent implements OnInit {

  datos: any[] = [];
  totalRegistros = 0;
  paginaActual = 0;
  totalPorPagina = 5;
  pageSizeOptions: number[] = [5, 10, 20, 50];
  filtrosMap: { [key: string]: string } = {};

  columnas = [
    { field: 'fechaProcesoTexto', header: 'Fecha', filtrable: true },
    { field: 'remitente', header: 'Remitente', filtrable: true },
    { field: 'asunto', header: 'Asunto', filtrable: true, wrap: true },
    {
      field: 'estado',
      header: 'Estado',
      filtrable: true,
      options: [
        { value: 'PROCESADO', label: 'Procesado' },
        { value: 'ERROR', label: 'Error' },
        { value: 'OMITIDO', label: 'Omitido' }
      ]
    },
    {
      field: 'respuestaTexto',
      header: 'Respondió',
      filtrable: true,
      options: [
        { value: 'true', label: 'Sí' },
        { value: 'false', label: 'No' }
      ]
    },
    { field: 'cargueIdTexto', header: 'Cargue #', filtrable: false },
    { field: 'detalle', header: 'Detalle', filtrable: true, wrap: true }
  ];

  constructor(
    public dialogRef: MatDialogRef<HistorialCorreoModalComponent>,
    @Inject(MAT_DIALOG_DATA) public data: { cuenta: CuentaCorreo },
    private cuentaCorreoService: CuentaCorreoService
  ) {}

  ngOnInit(): void {
    this.cargarHistorial();
  }

  cargarHistorial(): void {
    const cuentaId = this.data?.cuenta?.id;
    if (!cuentaId) {
      return;
    }

    this.cuentaCorreoService.listarHistorialPaginado(
      cuentaId,
      this.filtrosMap,
      this.paginaActual,
      this.totalPorPagina
    ).subscribe({
      next: (res: any) => {
        const items = res?.content || [];
        this.datos = items.map((item: any) => ({
          ...item,
          fechaProcesoTexto: item.fechaProceso
            ? String(item.fechaProceso).replace('T', ' ').substring(0, 19)
            : '',
          respuestaTexto: item.respuestaEnviada ? 'Sí' : 'No',
          cargueIdTexto: item.cargueId ? `#${item.cargueId}` : '-'
        }));
        this.totalRegistros = res?.totalElements || 0;
      },
      error: (err) => {
        console.error('Error cargando historial paginado de correos:', err);
      }
    });
  }

  paginar(event: PageEvent): void {
    this.paginaActual = event.pageIndex;
    this.totalPorPagina = event.pageSize;
    this.cargarHistorial();
  }

  onFiltrosChange(filtros: { [key: string]: string }): void {
    this.filtrosMap = filtros || {};
    this.paginaActual = 0;
    this.cargarHistorial();
  }

  cerrar(): void {
    this.dialogRef.close();
  }
}
