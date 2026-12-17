import { CommonModule } from '@angular/common';
import { Component, OnInit, Input, HostListener, ElementRef } from '@angular/core';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatDialogRef } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import Swal from 'sweetalert2';
import { LoginService } from '../../../services/login.service';

@Component({
  selector: 'app-common-form',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, MatIconModule],
  templateUrl: './common-form.component.html',
  styleUrl: './common-form.component.css'
})
export class CommonFormComponent implements OnInit {

  @Input() campos: any[] = [];
  @Input() data: any = {};
  @Input() service: any;

  form!: FormGroup;
  archivosSubidos: { [key: string]: File } = {};
  fileErrors: { [key: string]: string } = {};
  fileValidMessages: { [key: string]: string } = {};
  dropdownAbierto: { [key: string]: boolean } = {};
  filtrosSelect: { [key: string]: string } = {};
  verPassword: { [key: string]: boolean } = {};

  constructor(
    private fb: FormBuilder,
    private dialogRef: MatDialogRef<CommonFormComponent>,
    private loginService: LoginService,
    private elementRef: ElementRef
  ) {}

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    if (!this.elementRef.nativeElement.contains(event.target)) {
      this.dropdownAbierto = {};
    }
  }

  ngOnInit(): void {
    const group: any = {};

    this.campos.forEach(campo => {
      const validators = [];
      if (campo.required) validators.push(Validators.required);
      if (campo.type === 'email') validators.push(Validators.email);

      group[campo.name] = [
        this.data[campo.name] !== undefined && this.data[campo.name] !== null
          ? this.data[campo.name]
          : (campo.defaultValue !== undefined ? campo.defaultValue : ''),
        validators
      ];
    });

    this.form = this.fb.group(group);

    // 🔔 Escuchar cambios para campos condicionales (como 'estado')
    this.campos.forEach(campo => {
      if (campo.onChange) {
        this.form.get(campo.name)?.valueChanges.subscribe(val => {
          campo.onChange(val, this.campos, this.form);
        });
        // Ejecutar una vez al inicio con el valor por defecto
        campo.onChange(this.form.get(campo.name)?.value, this.campos, this.form);
      }
    });
  }

  // Capturar archivo cuando sea type === 'file' con validación dinámica
  onFileChange(event: any, fieldName: string): void {
    delete this.fileErrors[fieldName];
    delete this.fileValidMessages[fieldName];

    if (event.target.files && event.target.files.length > 0) {
      const file: File = event.target.files[0];
      const campo = this.campos.find(c => c.name === fieldName);

      if (campo) {
        const nombreLower = file.name.toLowerCase();
        const ext = nombreLower.includes('.') ? nombreLower.substring(nombreLower.lastIndexOf('.') + 1) : '';

        // 🛡️ Validación de extensión permitida
        if (campo.allowedExtensions && Array.isArray(campo.allowedExtensions) && campo.allowedExtensions.length > 0) {
          const permitidas = campo.allowedExtensions.map((e: string) => e.toLowerCase().replace('.', '').trim());
          if (!permitidas.includes(ext)) {
            const msg = `El archivo "${file.name}" (.${ext.toUpperCase()}) no es válido. Formatos permitidos: .${permitidas.join(', .').toUpperCase()}`;
            this.rechazarArchivoSeleccionado(event, fieldName, msg, !!campo.inlineFileValidation, 'Formato no permitido');
            return;
          }
        }

        // 🛡️ Validación de tamaño máximo en MB
        if (campo.maxSizeMb && campo.maxSizeMb > 0) {
          const maxMb = campo.maxSizeMb;
          const maxBytes = maxMb * 1024 * 1024;
          if (file.size > maxBytes) {
            const pesoRealMb = (file.size / (1024 * 1024)).toFixed(2);
            const msg = `El archivo "${file.name}" pesa ${pesoRealMb} MB y supera el tamaño máximo permitido de ${maxMb} MB.`;
            this.rechazarArchivoSeleccionado(event, fieldName, msg, !!campo.inlineFileValidation, 'Archivo demasiado grande');
            return;
          }
        }

        // 🛡️ Validación personalizada (ej. tipificación nit-numerofactura-tipo-identificador.pdf)
        if (typeof campo.validateFile === 'function') {
          const resultado = campo.validateFile(file);
          if (typeof resultado === 'string' && resultado.trim() !== '') {
            this.rechazarArchivoSeleccionado(event, fieldName, resultado, true, 'Tipificación inválida');
            return;
          }
          if (resultado && typeof resultado === 'object') {
            if (!resultado.valid) {
              this.rechazarArchivoSeleccionado(event, fieldName, resultado.message || 'Archivo inválido.', true, 'Tipificación inválida');
              return;
            }
            if (resultado.message) {
              this.fileValidMessages[fieldName] = resultado.message;
            }
          }
        }
      }

      this.archivosSubidos[fieldName] = file;
      const control = this.form.get(fieldName);
      control?.setValue(file.name);
      control?.setErrors(null);
      control?.updateValueAndValidity();
    }
  }

  private rechazarArchivoSeleccionado(
    event: any,
    fieldName: string,
    mensaje: string,
    inline: boolean,
    tituloSwal: string
  ): void {
    event.target.value = '';
    delete this.archivosSubidos[fieldName];
    delete this.fileValidMessages[fieldName];

    const control = this.form.get(fieldName);
    control?.setValue('');
    control?.markAsTouched();
    control?.setErrors({ customFileError: mensaje });

    if (inline) {
      this.fileErrors[fieldName] = mensaje;
    } else {
      Swal.fire({
        icon: 'warning',
        title: tituloSwal,
        text: mensaje,
        confirmButtonColor: '#1DA6BA'
      });
    }
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const formValues = { ...this.data, ...this.form.value };

    // 📎 Adjuntar los archivos reales seleccionados
    if (this.archivosSubidos && Object.keys(this.archivosSubidos).length > 0) {
      formValues.archivosSubidos = this.archivosSubidos;
      Object.keys(this.archivosSubidos).forEach(key => {
        if (this.archivosSubidos[key] instanceof File) {
          formValues[key] = this.archivosSubidos[key];
        }
      });
    }

    // ⚡ Normalizar código (quitar espacios al inicio y final)
    if (formValues.codigo && typeof formValues.codigo === 'string') {
      formValues.codigo = formValues.codigo.trim();
    }

    // ⚡ Normalizar IDs numéricos si vienen como String desde el <select> o <input>
    if (formValues.faseId) formValues.faseId = Number(formValues.faseId);
    if (formValues.extensionId) formValues.extensionId = Number(formValues.extensionId);
    if (formValues.tamanoMaximoMb) formValues.tamanoMaximoMb = Number(formValues.tamanoMaximoMb);
    if (formValues.identificadorCargue) formValues.identificadorCargue = Number(formValues.identificadorCargue);
    if (formValues.puertoImap) formValues.puertoImap = Number(formValues.puertoImap);
    if (formValues.puertoSmtp) formValues.puertoSmtp = Number(formValues.puertoSmtp);
    if (formValues.frecuenciaMinutos) formValues.frecuenciaMinutos = Number(formValues.frecuenciaMinutos);

    const usuarioActivo = this.loginService.getUserName();

    const request = formValues.id
      ? this.service.editar(formValues, usuarioActivo)
      : this.service.crear(formValues, usuarioActivo);

    request.subscribe({
      next: () => {
        Swal.fire({
          icon: 'success',
          title: 'Éxito',
          text: formValues.id
            ? 'Registro actualizado con éxito'
            : 'Registro creado con éxito',
          confirmButtonColor: '#1DA6BA'
        });
        this.dialogRef.close(true);
      },
      error: (err: any) => {
        console.error(err);
        const errorMsg = err.error?.error || err.error?.mensaje || (typeof err.error === 'string' ? err.error : (err.message || 'Ocurrió un error al procesar la solicitud'));
        Swal.fire({
          icon: 'error',
          title: 'Error de Validación',
          text: errorMsg,
          confirmButtonColor: '#1DA6BA'
        });
      }
    });
  }

  toggleSearchableSelect(fieldName: string, event: MouseEvent): void {
    event.stopPropagation();
    const estabaAbierto = !!this.dropdownAbierto[fieldName];
    this.dropdownAbierto = {};
    this.dropdownAbierto[fieldName] = !estabaAbierto;
    if (this.dropdownAbierto[fieldName]) {
      this.filtrosSelect[fieldName] = this.filtrosSelect[fieldName] || '';
    } else {
      this.form.get(fieldName)?.markAsTouched();
    }
  }

  getFilteredOptions(campo: any): any[] {
    const options = campo?.options || [];
    const term = (this.filtrosSelect[campo.name] || '').trim().toLowerCase();
    if (!term) {
      return options;
    }
    return options.filter((op: any) => {
      const label = String(op.label ?? '').toLowerCase();
      const value = String(op.value ?? '').toLowerCase();
      return label.includes(term) || value.includes(term);
    });
  }

  getSelectedOptionLabel(campo: any): string {
    const currentValue = this.form.get(campo.name)?.value;
    if (currentValue === null || currentValue === undefined || currentValue === '') {
      return '';
    }
    const found = (campo?.options || []).find((op: any) => String(op.value) === String(currentValue));
    return found ? found.label : String(currentValue);
  }

  selectSearchableOption(fieldName: string, value: any, event: MouseEvent): void {
    event.stopPropagation();
    const control = this.form.get(fieldName);
    control?.setValue(value);
    control?.markAsDirty();
    control?.markAsTouched();
    this.dropdownAbierto[fieldName] = false;
  }

  cerrar(): void {
    this.dialogRef.close();
  }
}
