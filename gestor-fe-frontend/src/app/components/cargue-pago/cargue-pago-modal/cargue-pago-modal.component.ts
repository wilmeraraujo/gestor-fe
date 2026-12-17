import { Component, ElementRef, Inject, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

import { CarguePagoService } from '../../../services/cargue-pago.service';
import { AlertService } from '../../../services/alert.service';
import { CarguePago } from '../../../models/cargue-pago';

@Component({
  selector: 'app-cargue-pago-modal',
  standalone: true,
  imports: [
    CommonModule,
    MatDialogModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule
  ],
  templateUrl: './cargue-pago-modal.component.html',
  styleUrl: './cargue-pago-modal.component.css'
})
export class CarguePagoModalComponent {

  @ViewChild('zipInput') zipInput!: ElementRef<HTMLInputElement>;

  archivoSeleccionado: File | null = null;
  arrastrando: boolean = false;
  subiendo: boolean = false;

  constructor(
    public dialogRef: MatDialogRef<CarguePagoModalComponent>,
    @Inject(MAT_DIALOG_DATA) public data: { usuario: string },
    private carguePagoService: CarguePagoService,
    private alertService: AlertService
  ) {}

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    if (!this.subiendo) {
      this.arrastrando = true;
    }
  }

  onDragLeave(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.arrastrando = false;
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.arrastrando = false;

    if (this.subiendo) return;

    const files = event.dataTransfer?.files;
    if (files && files.length > 0) {
      this.validarYAsignarArchivo(files[0]);
    }
  }

  onSeleccionarClick(): void {
    if (!this.subiendo && this.zipInput) {
      this.zipInput.nativeElement.click();
    }
  }

  onFileChange(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      this.validarYAsignarArchivo(input.files[0]);
    }
  }

  private validarYAsignarArchivo(file: File): void {
    if (!file.name.toLowerCase().endsWith('.zip')) {
      this.alertService.advertencia('Formato inválido. Solo se permite subir un archivo comprimido .ZIP.', 'Formato no permitido');
      return;
    }
    this.archivoSeleccionado = file;
  }

  quitarArchivo(event: Event): void {
    event.stopPropagation();
    this.archivoSeleccionado = null;
    if (this.zipInput) {
      this.zipInput.nativeElement.value = '';
    }
  }

  formatearTamano(bytes: number): string {
    if (!bytes) return '0 KB';
    if (bytes < 1024 * 1024) {
      return `${(bytes / 1024).toFixed(1)} KB`;
    }
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
  }

  subir(): void {
    if (!this.archivoSeleccionado || this.subiendo) {
      return;
    }

    this.subiendo = true;
    this.carguePagoService.cargarZip(this.archivoSeleccionado, this.data?.usuario || 'SISTEMA').subscribe({
      next: (cargue: CarguePago) => {
        this.subiendo = false;
        this.dialogRef.close(cargue);
      },
      error: (err) => {
        this.subiendo = false;
        const msg = typeof err?.error === 'string'
          ? err.error
          : (err?.error?.message || err?.message || 'No fue posible iniciar el cargue del archivo ZIP.');
        this.alertService.error(msg, 'Error al cargar ZIP');
      }
    });
  }

  cerrar(): void {
    if (!this.subiendo) {
      this.dialogRef.close(null);
    }
  }
}
