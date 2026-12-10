import { CommonModule } from '@angular/common';
import { Component, Inject, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTooltipModule } from '@angular/material/tooltip';
import { forkJoin } from 'rxjs';

import { Factura } from '../../../models/factura';
import { CentroCosto } from '../../../models/centro-costo';
import { AsignacionCentroCosto } from '../../../models/asignacion-centro-costo';
import { CentroCostoService } from '../../../services/centro-costo.service';
import { FacturaService } from '../../../services/factura.service';
import { LoginService } from '../../../services/login.service';
import { AlertService } from '../../../services/alert.service';

export interface AsignarCentroCostoDialogData {
  factura: Factura;
}

interface FilaCentroCosto {
  centroCostoId: number | null;
  nit: string;
  codigoCentroCosto: string;
  descripcionCentroCosto: string;
  porcentaje: number;
  valor: number;
}

@Component({
  selector: 'app-asignar-centro-costo-modal',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatDialogModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatTooltipModule
  ],
  templateUrl: './asignar-centro-costo-modal.component.html',
  styleUrl: './asignar-centro-costo-modal.component.css'
})
export class AsignarCentroCostoModalComponent implements OnInit {

  factura: Factura;
  valorTotalFactura: number = 0;

  centrosPorNit: CentroCosto[] = [];
  todosCentros: CentroCosto[] = [];
  mostrarTodos: boolean = false;
  filtroTexto: string = '';

  filas: FilaCentroCosto[] = [];
  editadoManual: boolean = false;

  cargando: boolean = true;
  guardando: boolean = false;

  private centroCostoService = inject(CentroCostoService);
  private facturaService = inject(FacturaService);
  private loginService = inject(LoginService);
  private alertService = inject(AlertService);

  constructor(
    public dialogRef: MatDialogRef<AsignarCentroCostoModalComponent>,
    @Inject(MAT_DIALOG_DATA) public data: AsignarCentroCostoDialogData
  ) {
    this.factura = data.factura;
    this.valorTotalFactura = Number(data.factura?.valorTotal || 0);
  }

  ngOnInit(): void {
    this.cargarDatos();
  }

  cargarDatos(): void {
    this.cargando = true;
    const nit = (this.factura?.nit || '').trim();

    forkJoin({
      asignados: this.facturaService.listarCentrosCosto(this.factura.id),
      activos: this.centroCostoService.listarActivos()
    }).subscribe({
      next: ({ asignados, activos }) => {
        const listaActivos = (activos || []).filter(c => c && !c.deletedAt);
        this.todosCentros = listaActivos;
        this.centrosPorNit = nit
          ? listaActivos.filter(c => String(c.nit || '').trim().toLowerCase() === nit.toLowerCase())
          : listaActivos;

        if (this.centrosPorNit.length === 0 && this.todosCentros.length > 0) {
          this.mostrarTodos = true;
        }

        if (asignados && asignados.length > 0) {
          this.filas = asignados.map(a => ({
            centroCostoId: a.centroCostoId,
            nit: a.nit || nit,
            codigoCentroCosto: a.codigoCentroCosto,
            descripcionCentroCosto: a.descripcionCentroCosto || '',
            porcentaje: Number(a.porcentaje),
            valor: Number(a.valor)
          }));
          this.editadoManual = true;
        } else {
          this.filas = [this.crearFilaVacia(100, this.valorTotalFactura)];
          this.editadoManual = false;
        }

        this.cargando = false;
      },
      error: (err) => {
        console.error('Error cargando centros de costo:', err);
        this.cargando = false;
        this.alertService.error('No se pudieron cargar los centros de costo.');
      }
    });
  }

  get catalogoDisponible(): CentroCosto[] {
    const base = this.mostrarTodos ? this.todosCentros : this.centrosPorNit;
    const term = (this.filtroTexto || '').trim().toLowerCase();
    if (!term) {
      return base;
    }
    return base.filter(c =>
      (c.codigo && c.codigo.toLowerCase().includes(term)) ||
      (c.descripcion && c.descripcion.toLowerCase().includes(term)) ||
      (c.nit && c.nit.toLowerCase().includes(term))
    );
  }

  opcionesParaFila(index: number): CentroCosto[] {
    const base = this.catalogoDisponible;
    const seleccionadoActual = this.filas[index]?.centroCostoId;
    if (seleccionadoActual && !base.some(c => c.id === seleccionadoActual)) {
      const encontrado = this.todosCentros.find(c => c.id === seleccionadoActual);
      if (encontrado) {
        return [encontrado, ...base];
      }
    }
    return base;
  }

  estaUsadoEnOtraFila(centroCostoId: number, currentIndex: number): boolean {
    return this.filas.some((f, idx) => idx !== currentIndex && f.centroCostoId === centroCostoId);
  }

  onSeleccionarCentro(index: number, centroCostoId: number | null): void {
    const fila = this.filas[index];
    if (!fila) return;
    fila.centroCostoId = centroCostoId ? Number(centroCostoId) : null;
    const encontrado = this.todosCentros.find(c => c.id === fila.centroCostoId);
    if (encontrado) {
      fila.nit = encontrado.nit || this.factura.nit;
      fila.codigoCentroCosto = encontrado.codigo;
      fila.descripcionCentroCosto = encontrado.descripcion;
    } else {
      fila.codigoCentroCosto = '';
      fila.descripcionCentroCosto = '';
    }
  }

  agregarCentroCosto(): void {
    if (this.filas.length === 0) {
      this.filas.push(this.crearFilaVacia(100, this.valorTotalFactura));
      this.editadoManual = false;
      return;
    }

    const sumaPctActual = this.totalPorcentaje;
    const sumaValActual = this.totalValor;
    const debeRedistribuirEquitativo = !this.editadoManual || Math.abs(sumaPctActual - 100) <= 0.05;

    this.filas.push(this.crearFilaVacia(0, 0));

    if (debeRedistribuirEquitativo) {
      this.redistribuirEquitativamente(false);
    } else {
      const ultima = this.filas[this.filas.length - 1];
      const pctRestante = Math.max(0, this.round2(100 - sumaPctActual));
      const valRestante = Math.max(0, this.round2(this.valorTotalFactura - sumaValActual));
      ultima.porcentaje = pctRestante;
      ultima.valor = valRestante;
    }
  }

  quitarCentroCosto(index: number): void {
    if (this.filas.length <= 1) {
      this.filas = [this.crearFilaVacia(100, this.valorTotalFactura)];
      this.editadoManual = false;
      return;
    }

    this.filas.splice(index, 1);

    if (!this.editadoManual || this.filas.length === 1) {
      this.redistribuirEquitativamente(false);
    }
  }

  redistribuirEquitativamente(marcarManual: boolean = false): void {
    const n = this.filas.length;
    if (n === 0) return;

    const pctBase = this.round2(100 / n);
    const valBase = this.round2(this.valorTotalFactura / n);

    let acumuladoPct = 0;
    let acumuladoVal = 0;

    for (let i = 0; i < n; i++) {
      if (i < n - 1) {
        this.filas[i].porcentaje = pctBase;
        this.filas[i].valor = valBase;
        acumuladoPct = this.round2(acumuladoPct + pctBase);
        acumuladoVal = this.round2(acumuladoVal + valBase);
      } else {
        this.filas[i].porcentaje = this.round2(100 - acumuladoPct);
        this.filas[i].valor = this.round2(this.valorTotalFactura - acumuladoVal);
      }
    }

    this.editadoManual = marcarManual;
  }

  onPorcentajeChange(index: number, nuevoPorcentaje: any): void {
    this.editadoManual = true;
    const pct = Number(nuevoPorcentaje);
    const fila = this.filas[index];
    if (!fila) return;

    if (isNaN(pct) || pct < 0) {
      fila.porcentaje = 0;
      fila.valor = 0;
      return;
    }

    fila.porcentaje = pct;
    fila.valor = this.round2((this.valorTotalFactura * pct) / 100);
  }

  onValorChange(index: number, nuevoValor: any): void {
    this.editadoManual = true;
    const val = Number(nuevoValor);
    const fila = this.filas[index];
    if (!fila) return;

    if (isNaN(val) || val < 0) {
      fila.valor = 0;
      fila.porcentaje = 0;
      return;
    }

    fila.valor = val;
    fila.porcentaje = this.valorTotalFactura > 0
      ? this.round4((val / this.valorTotalFactura) * 100)
      : 0;
  }

  completarRestanteEnFila(index: number): void {
    const otrosPct = this.filas.reduce((acc, f, idx) => idx === index ? acc : acc + Number(f.porcentaje || 0), 0);
    const otrosVal = this.filas.reduce((acc, f, idx) => idx === index ? acc : acc + Number(f.valor || 0), 0);
    this.filas[index].porcentaje = Math.max(0, this.round2(100 - otrosPct));
    this.filas[index].valor = Math.max(0, this.round2(this.valorTotalFactura - otrosVal));
    this.editadoManual = true;
  }

  get totalPorcentaje(): number {
    return this.round2(this.filas.reduce((acc, f) => acc + Number(f.porcentaje || 0), 0));
  }

  get totalValor(): number {
    return this.round2(this.filas.reduce((acc, f) => acc + Number(f.valor || 0), 0));
  }

  get porcentajePendiente(): number {
    return this.round2(100 - this.totalPorcentaje);
  }

  get valorPendiente(): number {
    return this.round2(this.valorTotalFactura - this.totalValor);
  }

  get esDistribucionValida(): boolean {
    if (this.filas.length === 0) return false;
    const ids = new Set<number>();
    for (const f of this.filas) {
      if (!f.centroCostoId || Number(f.porcentaje) <= 0 || Number(f.valor) <= 0) {
        return false;
      }
      if (ids.has(f.centroCostoId)) {
        return false;
      }
      ids.add(f.centroCostoId);
    }
    const pctOk = Math.abs(this.totalPorcentaje - 100) <= 0.05;
    const valOk = this.valorTotalFactura <= 0 || Math.abs(this.totalValor - this.valorTotalFactura) <= 1;
    return pctOk && valOk;
  }

  guardar(): void {
    if (!this.esDistribucionValida || this.guardando) {
      return;
    }

    const usuario = this.loginService.getUserName() || 'SISTEMA';
    const payload: { usuario: string; asignaciones: AsignacionCentroCosto[] } = {
      usuario,
      asignaciones: this.filas.map(f => ({
        centroCostoId: Number(f.centroCostoId),
        nit: f.nit || this.factura.nit,
        codigoCentroCosto: f.codigoCentroCosto,
        descripcionCentroCosto: f.descripcionCentroCosto,
        porcentaje: Number(f.porcentaje),
        valor: Number(f.valor)
      }))
    };

    this.guardando = true;
    this.facturaService.asignarCentrosCosto(this.factura.id, payload).subscribe({
      next: () => {
        this.guardando = false;
        this.alertService.exito(
          `Distribución de centros de costo guardada exitosamente para la factura No. ${this.factura.numeroFactura}.`,
          'Centros de Costo Asignados'
        );
        this.dialogRef.close(true);
      },
      error: (err) => {
        this.guardando = false;
        console.error('Error al guardar centros de costo:', err);
        const msg = err?.error?.error || err?.error?.message || 'No se pudo guardar la asignación de centros de costo.';
        this.alertService.error(msg);
      }
    });
  }

  cerrar(): void {
    this.dialogRef.close(false);
  }

  private crearFilaVacia(porcentaje: number, valor: number): FilaCentroCosto {
    return {
      centroCostoId: null,
      nit: this.factura?.nit || '',
      codigoCentroCosto: '',
      descripcionCentroCosto: '',
      porcentaje: this.round2(porcentaje),
      valor: this.round2(valor)
    };
  }

  private round2(n: number): number {
    return Math.round((Number(n || 0) + Number.EPSILON) * 100) / 100;
  }

  private round4(n: number): number {
    return Math.round((Number(n || 0) + Number.EPSILON) * 10000) / 10000;
  }
}
