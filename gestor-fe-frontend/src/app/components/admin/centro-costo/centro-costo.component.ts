import { Component, OnInit } from '@angular/core';
import { DataTableComponent } from '../../../shared/components/data-table/data-table.component';
import { CommonListarComponent } from '../../common-listar.component';
import { CentroCosto } from '../../../models/centro-costo';
import { CentroCostoService } from '../../../services/centro-costo.service';
import { PrestadorService } from '../../../services/prestador.service';
import { Prestador } from '../../../models/prestador';
import { MatDialog } from '@angular/material/dialog';
import { ModalComponent } from '../../../shared/components/modal/modal.component';

@Component({
  selector: 'app-centro-costo',
  standalone: true,
  imports: [DataTableComponent],
  templateUrl: './centro-costo.component.html',
  styleUrl: './centro-costo.component.css'
})
export class CentroCostoComponent extends CommonListarComponent<CentroCosto, CentroCostoService> implements OnInit {

  override titulo = 'Centro de costo';
  prestadoresOptions: { value: string; label: string }[] = [];

  columnas = [

    {
      field: 'id',
      header: 'ID'
    },

    {
      field: 'nit',
      header: 'NIT'
    },

    {
      field: 'codigo',
      header: 'Código'
    },

    {
      field: 'descripcion',
      header: 'Descripción'
    },

    {
      field: 'estadoActivo',
      header: 'Estado'
    }

  ];

  constructor(
    service: CentroCostoService,
    private prestadorService: PrestadorService,
    private dialog: MatDialog
  ) {
    super(service);
  }

  ngOnInit(): void {
    this.cargarPrestadores();
    this.calcularRangos();
  }

  private cargarPrestadores(callback?: () => void): void {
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
  }

  private getCamposModal(nitActual?: string): any[] {
    const opciones = [...this.prestadoresOptions];
    if (nitActual && !opciones.some(op => String(op.value) === String(nitActual))) {
      opciones.unshift({ value: nitActual, label: nitActual });
    }

    return [
      {
        name: 'nit',
        label: 'NIT - Prestador / Cliente',
        type: 'searchable-select',
        placeholder: 'Seleccione un prestador...',
        searchPlaceholder: 'Buscar por NIT o razón social...',
        options: opciones,
        required: true
      },
      {
        name: 'codigo',
        label: 'Código',
        type: 'text',
        required: true
      },
      {
        name: 'descripcion',
        label: 'Descripción',
        type: 'text',
        required: true
      }
    ];
  }

  agregar(): void {
    const abrirModal = () => {
      const dialogRef = this.dialog.open(ModalComponent, {
        width: '550px',
        data: {
          titulo: 'Nuevo centro de costo',
          campos: this.getCamposModal(),
          formData: {},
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
      this.cargarPrestadores(abrirModal);
    } else {
      abrirModal();
    }
  }

  editar(row: CentroCosto): void {
    const abrirModal = () => {
      const dialogRef = this.dialog.open(ModalComponent, {
        width: '550px',
        data: {
          titulo: 'Editar centro de costo',
          campos: this.getCamposModal(row?.nit),
          formData: row,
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
      this.cargarPrestadores(abrirModal);
    } else {
      abrirModal();
    }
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

  deletedAt(row: CentroCosto): void {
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
