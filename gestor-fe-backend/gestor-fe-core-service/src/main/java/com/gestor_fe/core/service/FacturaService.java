package com.gestor_fe.core.service;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import com.gestor_fe.core.dto.AsignacionCentroCostoRequestDto;
import com.gestor_fe.core.dto.FacturaFilterDto;
import com.gestor_fe.core.dto.GestionDto;
import com.gestor_fe.core.entity.AsignacionCentroCosto;
import com.gestor_fe.core.entity.Factura;

public interface FacturaService {

    Optional<Factura> findById(Long id);
    Page<Factura> findByNitAndDeletedAtIsNull(String nit, Pageable pageable);
    Page<Factura> findByFaseIdAndDeletedAtIsNull(Long faseId, Pageable pageable);
    Page<Factura> findByFaseActiva(Long faseId, Pageable pageable);
    Page<Factura> findByDeletedAtIsNull(Pageable pageable);

    // TRANSICIÓN DE FASE CON DTO
    Factura procesarTransicionFase(Long id, Long faseActualId, GestionDto dto);

    // MÉTODOS MULTIPART CON PARÁMETRO 'USUARIO'
    Factura procesarCausacionFase2(Long id, String codigoTipoRegistroContable, String numeroCausacion, String usuario, MultipartFile archivoCausacion);
    Factura procesarPagoFase4(Long id, String codigoTipoRegistroContable, String numeroCausacion, String usuario, MultipartFile soporteTb, MultipartFile comprobantePago);
    Factura asignarConcepto(Long id, String codigoConcepto, String usuario);
    Factura actualizarPila(Long id, boolean actualizarPila, String pila, boolean actualizarAnioMesPila, String anioMesPila, String usuario);
    List<AsignacionCentroCosto> listarCentrosCostoPorFactura(Long facturaId);
    Factura asignarCentrosCosto(Long facturaId, AsignacionCentroCostoRequestDto request);

    // AUXILIARES Y CRITERIA
    List<String> findExistingCufes(List<String> cufes);
    List<String> findExistingNitFacturas(List<String> nitFacturas);
    Page<Factura> buscarConCriteria(FacturaFilterDto filtro, Pageable pageable);
    Page<Factura> buscarTrazabilidadSegunRol(String nitPrestador, List<String> rolesUsuario, FacturaFilterDto filtro, Pageable pageable);
    byte[] exportarFacturasExcel(String nitPrestador, List<String> rolesUsuario, FacturaFilterDto filtro);
    byte[] exportarFormato1001Excel(String nitPrestador, List<String> rolesUsuario, FacturaFilterDto filtro);
    byte[] exportarFormato1003Excel(String nitPrestador, List<String> rolesUsuario, FacturaFilterDto filtro);
    byte[] exportarFormato1005Excel(String nitPrestador, List<String> rolesUsuario, FacturaFilterDto filtro);
    byte[] exportarFormato1006Excel(String nitPrestador, List<String> rolesUsuario, FacturaFilterDto filtro);
    byte[] exportarFormato1007Excel(String nitPrestador, List<String> rolesUsuario, FacturaFilterDto filtro);
    byte[] exportarFormatosExogenaConsolidadoExcel(String nitPrestador, List<String> rolesUsuario, FacturaFilterDto filtro);
}