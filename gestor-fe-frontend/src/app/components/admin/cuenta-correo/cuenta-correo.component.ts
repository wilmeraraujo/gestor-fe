import { Component, OnInit } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import Swal from 'sweetalert2';

import { DataTableComponent } from '../../../shared/components/data-table/data-table.component';
import { CommonListarComponent } from '../../common-listar.component';
import { CuentaCorreo } from '../../../models/cuenta-correo';
import { CuentaCorreoService } from '../../../services/cuenta-correo.service';
import { PrestadorService } from '../../../services/prestador.service';
import { Prestador } from '../../../models/prestador';
import { MovimientoService } from '../../../services/movimiento.service';
import { ModalComponent } from '../../../shared/components/modal/modal.component';
import { HistorialCorreoModalComponent } from './historial-correo-modal/historial-correo-modal.component';

@Component({
  selector: 'app-cuenta-correo',
  standalone: true,
  imports: [DataTableComponent],
  templateUrl: './cuenta-correo.component.html',
  styleUrl: './cuenta-correo.component.css'
})
export class CuentaCorreoComponent extends CommonListarComponent<CuentaCorreo, CuentaCorreoService> implements OnInit {

  override titulo = 'Buzones de correo (Recepción automática)';
  prestadoresOptions: { value: string; label: string }[] = [];
  movimientosOptions: { value: string; label: string }[] = [];

  columnas = [
    { field: 'id', header: 'ID' },
    { field: 'nit', header: 'NIT' },
    { field: 'codigo', header: 'Código' },
    { field: 'descripcion', header: 'Descripción' },
    { field: 'correo', header: 'Correo' },
    { field: 'proveedor', header: 'Proveedor' },
    { field: 'fechaInicioLectura', header: 'Inicio Lectura' },
    { field: 'ultimoEstado', header: 'Última Sinc.' },
    { field: 'estadoActivo', header: 'Estado' }
  ];

  constructor(
    service: CuentaCorreoService,
    private prestadorService: PrestadorService,
    private movimientoService: MovimientoService,
    private dialog: MatDialog
  ) {
    super(service);
  }

  ngOnInit(): void {
    this.cargarCatalogos();
    this.calcularRangos();
  }

  private cargarCatalogos(callback?: () => void): void {
    this.prestadorService.getPaginableActivos('0', '2000').subscribe({
      next: (resp: any) => {
        const prestadores: Prestador[] = resp?.content || (Array.isArray(resp) ? resp : []);
        this.prestadoresOptions = prestadores
          .filter(p => p && p.nit)
          .map(p => ({
            value: p.nit,
            label: `${p.nit} - ${p.razonSocial || ''}`.trim()
          }));
        if (callback) {
          callback();
        }
      },
      error: (err) => {
        console.error('Error al cargar prestadores:', err);
        if (callback) {
          callback();
        }
      }
    });

    this.movimientoService.listar().subscribe({
      next: (movs) => {
        this.movimientosOptions = (movs || [])
          .filter(m => !m.deletedAt)
          .map(m => ({
            value: m.codigo || String(m.id),
            label: m.codigo ? `${m.codigo} - ${m.descripcion}` : m.descripcion
          }));
      },
      error: (err) => console.error('Error al cargar movimientos:', err)
    });
  }

  private hoyIso(): string {
    const d = new Date();
    const yyyy = d.getFullYear();
    const mm = String(d.getMonth() + 1).padStart(2, '0');
    const dd = String(d.getDate()).padStart(2, '0');
    return `${yyyy}-${mm}-${dd}`;
  }

  private getCamposModal(esEdicion: boolean, nitActual?: string): any[] {
    const opcionesNit = [...this.prestadoresOptions];
    if (nitActual && !opcionesNit.some(op => String(op.value) === String(nitActual))) {
      opcionesNit.unshift({ value: nitActual, label: nitActual });
    }

    return [
      {
        name: 'nit',
        label: 'NIT - Prestador / Cliente',
        type: 'searchable-select',
        placeholder: 'Seleccione un prestador...',
        searchPlaceholder: 'Buscar por NIT o razón social...',
        options: opcionesNit,
        required: true
      },
      {
        name: 'codigo',
        label: 'Código',
        type: 'text',
        placeholder: 'Ej: BUZON-01',
        required: true
      },
      {
        name: 'descripcion',
        label: 'Descripción',
        type: 'text',
        placeholder: 'Ej: Buzón de facturación Gmail cliente',
        required: true
      },
      {
        name: 'proveedor',
        label: 'Proveedor de correo',
        type: 'select',
        options: [
          { value: 'GMAIL', label: 'Gmail (IMAPS + App Password)' },
          { value: 'IMAP_PERSONALIZADO', label: 'Otro servidor IMAP / Dominio propio' }
        ],
        required: true,
        onChange: (val: string, _campos: any[], form: any) => {
          if (val === 'GMAIL') {
            if (!form.get('hostImap')?.value) form.get('hostImap')?.setValue('imap.gmail.com');
            if (!form.get('puertoImap')?.value) form.get('puertoImap')?.setValue(993);
            if (!form.get('hostSmtp')?.value) form.get('hostSmtp')?.setValue('smtp.gmail.com');
            if (!form.get('puertoSmtp')?.value) form.get('puertoSmtp')?.setValue(587);
          }
        }
      },
      {
        name: 'correo',
        label: 'Correo electrónico',
        type: 'email',
        placeholder: 'ejemplo@gmail.com',
        required: true
      },
      {
        name: 'password',
        label: esEdicion ? 'Contraseña / App Password (opcional al editar)' : 'Contraseña / App Password',
        type: 'password',
        placeholder: esEdicion ? 'Dejar vacío para conservar la actual' : 'xxxx xxxx xxxx xxxx',
        hint: 'En Gmail requiere Verificación en 2 pasos y Contraseña de aplicación de 16 caracteres.',
        required: !esEdicion
      },
      {
        name: 'hostImap',
        label: 'Servidor IMAP',
        type: 'text',
        required: true
      },
      {
        name: 'puertoImap',
        label: 'Puerto IMAP',
        type: 'number',
        required: true
      },
      {
        name: 'hostSmtp',
        label: 'Servidor SMTP (para responder errores)',
        type: 'text',
        required: true
      },
      {
        name: 'puertoSmtp',
        label: 'Puerto SMTP',
        type: 'number',
        required: true
      },
      {
        name: 'codigoMovimiento',
        label: 'Tipo de movimiento por defecto',
        type: 'select',
        options: this.movimientosOptions,
        required: false
      },
      {
        name: 'fechaInicioLectura',
        label: 'Fecha de inicio de lectura automática',
        type: 'date',
        hint: 'Solo se leerán correos recibidos desde esta fecha en adelante.',
        required: true
      },
      {
        name: 'frecuenciaMinutos',
        label: 'Frecuencia de revisión (minutos)',
        type: 'number',
        required: true
      },
      {
        name: 'carpetaEntrada',
        label: 'Carpeta de entrada',
        type: 'text',
        required: true
      },
      {
        name: 'carpetaProcesados',
        label: 'Carpeta para procesados (opcional)',
        type: 'text',
        placeholder: 'Ej: Procesados (dejar vacío para mantener en INBOX)',
        required: false
      },
      {
        name: 'carpetaError',
        label: 'Carpeta para errores (opcional)',
        type: 'text',
        placeholder: 'Ej: ErroresFE',
        required: false
      },
      {
        name: 'filtroAsunto',
        label: 'Filtro por asunto (opcional)',
        type: 'text',
        placeholder: 'Ej: Factura',
        required: false
      },
      {
        name: 'filtroRemitente',
        label: 'Filtro por remitente (opcional)',
        type: 'text',
        placeholder: 'Ej: @dominio.com',
        required: false
      },
      {
        name: 'soloNoLeidos',
        label: 'Leer únicamente correos no leídos',
        type: 'checkbox',
        required: false
      },
      {
        name: 'responderErrores',
        label: 'Responder automáticamente por correo si faltan soportes o pareja XML/PDF',
        type: 'checkbox',
        required: false
      }
    ];
  }

  agregar(): void {
    const abrirModal = () => {
      const dialogRef = this.dialog.open(ModalComponent, {
        width: '620px',
        data: {
          titulo: 'Nuevo buzón de correo',
          campos: this.getCamposModal(false),
          formData: {
            proveedor: 'GMAIL',
            hostImap: 'imap.gmail.com',
            puertoImap: 993,
            usarSsl: true,
            hostSmtp: 'smtp.gmail.com',
            puertoSmtp: 587,
            carpetaEntrada: 'INBOX',
            frecuenciaMinutos: 5,
            fechaInicioLectura: this.hoyIso(),
            soloNoLeidos: true,
            responderErrores: true
          },
          service: this.service
        }
      });

      dialogRef.afterClosed().subscribe(result => {
        if (result) {
          this.calcularRangos();
        }
      });
    };

    if (this.prestadoresOptions.length === 0) {
      this.cargarCatalogos(abrirModal);
    } else {
      abrirModal();
    }
  }

  editar(row: CuentaCorreo): void {
    const abrirModal = () => {
      const dialogRef = this.dialog.open(ModalComponent, {
        width: '620px',
        data: {
          titulo: 'Editar buzón de correo',
          campos: this.getCamposModal(true, row?.nit),
          formData: { ...row, password: '' },
          service: this.service
        }
      });

      dialogRef.afterClosed().subscribe(result => {
        if (result) {
          this.calcularRangos();
        }
      });
    };

    if (this.prestadoresOptions.length === 0) {
      this.cargarCatalogos(abrirModal);
    } else {
      abrirModal();
    }
  }

  onProbarConexion(row: CuentaCorreo): void {
    Swal.fire({
      title: 'Probando conexión...',
      text: `Verificando acceso IMAPS y SMTP para ${row.correo}`,
      allowOutsideClick: false,
      didOpen: () => Swal.showLoading()
    });

    this.service.probarConexion(row.id).subscribe({
      next: (res) => {
        this.calcularRangos();
        Swal.fire({
          icon: 'success',
          title: 'Conexión exitosa',
          text: res?.mensaje || 'Buzón conectado correctamente.',
          confirmButtonColor: '#1DA6BA'
        });
      },
      error: (err) => {
        this.calcularRangos();
        const msg = err?.error?.mensaje || err?.error?.error || 'No se pudo conectar con el buzón.';
        Swal.fire({
          icon: 'error',
          title: 'Error de conexión',
          text: msg,
          confirmButtonColor: '#1DA6BA'
        });
      }
    });
  }

  onSincronizar(row: CuentaCorreo): void {
    const fechaDefectoDesde = row.fechaInicioLectura || this.hoyIso();
    const fechaDefectoHasta = this.hoyIso();

    Swal.fire({
      title: 'Sincronizar / Reprocesar correos',
      html: `
        <div style="text-align:left; font-size: 14px;">
          <p class="mb-2"><strong>Buzón:</strong> ${row.correo} (NIT: ${row.nit})</p>
          <div class="mb-2">
            <label for="swal-desde" class="form-label mb-1">Fecha desde:</label>
            <input id="swal-desde" type="date" class="form-control" value="${fechaDefectoDesde}">
          </div>
          <div class="mb-2">
            <label for="swal-hasta" class="form-label mb-1">Fecha hasta:</label>
            <input id="swal-hasta" type="date" class="form-control" value="${fechaDefectoHasta}">
          </div>
          <div class="form-check mt-3">
            <input id="swal-forzar" type="checkbox" class="form-check-input">
            <label for="swal-forzar" class="form-check-label">
              Reprocesar correos leídos o con error en este período
            </label>
          </div>
          <small class="text-muted d-block mt-2">
            Los correos ya cargados exitosamente (con lote activo) no se duplicarán.
          </small>
        </div>
      `,
      showCancelButton: true,
      confirmButtonText: 'Ejecutar sincronización',
      cancelButtonText: 'Cancelar',
      confirmButtonColor: '#1DA6BA',
      preConfirm: () => {
        const desdeEl = document.getElementById('swal-desde') as HTMLInputElement;
        const hastaEl = document.getElementById('swal-hasta') as HTMLInputElement;
        const forzarEl = document.getElementById('swal-forzar') as HTMLInputElement;
        return {
          fechaDesde: desdeEl?.value || null,
          fechaHasta: hastaEl?.value || null,
          forzarReproceso: !!forzarEl?.checked
        };
      }
    }).then((result) => {
      if (!result.isConfirmed || !result.value) {
        return;
      }

      Swal.fire({
        title: 'Leyendo buzón de correo...',
        text: `Descargando y validando adjuntos para ${row.correo}`,
        allowOutsideClick: false,
        didOpen: () => Swal.showLoading()
      });

      this.service.sincronizar(row.id, result.value).subscribe({
        next: (res) => {
          this.calcularRangos();
          Swal.fire({
            icon: res?.errores > 0 ? 'warning' : 'success',
            title: 'Sincronización completada',
            html: `
              <div style="text-align:left; font-size: 14px;">
                <p>${res?.mensaje || ''}</p>
                <ul>
                  <li><strong>Revisados:</strong> ${res?.leidos ?? 0}</li>
                  <li><strong>Cargados:</strong> ${res?.procesados ?? 0}</li>
                  <li><strong>Con error:</strong> ${res?.errores ?? 0}</li>
                  <li><strong>Omitidos:</strong> ${res?.omitidos ?? 0}</li>
                </ul>
              </div>
            `,
            confirmButtonColor: '#1DA6BA'
          });
        },
        error: (err) => {
          this.calcularRangos();
          const msg = err?.error?.mensaje || err?.error?.error || 'Ocurrió un error al sincronizar el buzón.';
          Swal.fire({
            icon: 'error',
            title: 'Error en sincronización',
            text: msg,
            confirmButtonColor: '#1DA6BA'
          });
        }
      });
    });
  }

  onVerHistorialCorreo(row: CuentaCorreo): void {
    this.dialog.open(HistorialCorreoModalComponent, {
      width: '94vw',
      maxWidth: '1320px',
      data: { cuenta: row }
    });
  }

  buscar(texto: string): void {
    if (!texto || texto.trim() === '') {
      this.calcularRangos();
      return;
    }

    this.service.buscar(texto).subscribe(response => {
      this.lista = response;
      this.totalRegistros = response.length;
    });
  }

  deletedAt(row: CuentaCorreo): void {
    if (!confirm(`¿Desea eliminar el registro ${row.descripcion}?`)) {
      return;
    }

    this.service.deletedAt(row.id).subscribe({
      next: () => {
        this.calcularRangos();
      },
      error: (err) => {
        console.error(err);
      }
    });
  }
}
