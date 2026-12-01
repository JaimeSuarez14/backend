package com.incidencia.backend.incidencia.controller;

import com.incidencia.backend.incidencia.service.IncidenciaService;
import com.incidencia.backend.historialIncidencia.dto.HistorialResponseDTO;
import com.incidencia.backend.incidencia.dto.CambioEstadoRequestDTO;
import com.incidencia.backend.incidencia.dto.ClasificacionRequestDTO;
import com.incidencia.backend.incidencia.dto.IncidenciaRequestDTO;
import com.incidencia.backend.incidencia.dto.IncidenciaResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/incidencias")
@RequiredArgsConstructor
public class IncidenciaController {

  private final IncidenciaService incidenciaService;

  // Crear incidencia (Trabajador o Admin)
  @PostMapping
  @PreAuthorize("hasAnyRole('EMPLEADO', 'ADMIN')")
  public ResponseEntity<IncidenciaResponseDTO> crear(@Valid @RequestBody IncidenciaRequestDTO dto) {
    return new ResponseEntity<>(incidenciaService.crearIncidencia(dto), HttpStatus.CREATED);
  }

  // Asignar técnico (Solo Admin)
  @PatchMapping("/{id}/asignar/{tecnicoId}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<Void> asignarTecnico(@PathVariable Long id, @PathVariable Long tecnicoId) {
    incidenciaService.asignarTecnico(id, tecnicoId);
    return ResponseEntity.noContent().build();
  }

   // 2. Listar incidencias con paginación (Admin y Técnicos ven todo. Trabajadores solo las suyas - esto se puede ajustar luego)
    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLEADO', 'TECNICO', 'ADMIN', 'BOT')")
    public ResponseEntity<Page<IncidenciaResponseDTO>> listar(Pageable pageable) {
        return ResponseEntity.ok(incidenciaService.listarIncidencias(pageable));
    }

    // 3. Obtener detalle de una incidencia
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'TECNICO', 'ADMIN', 'BOT')")
    public ResponseEntity<IncidenciaResponseDTO> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(incidenciaService.obtenerPorId(id));
    }

    // 5. Cambiar estado (Técnico y Admin)
    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
    public ResponseEntity<IncidenciaResponseDTO> cambiarEstado(
            @PathVariable Long id, 
            @Valid @RequestBody CambioEstadoRequestDTO dto) {
        return ResponseEntity.ok(incidenciaService.cambiarEstado(id, dto));
    }

    // 6. Ver historial de la incidencia
    @GetMapping("/{id}/historial")
    @PreAuthorize("hasAnyRole('EMPLEADO', 'TECNICO', 'ADMIN')")
    public ResponseEntity<List<HistorialResponseDTO>> historial(@PathVariable Long id) {
        return ResponseEntity.ok(incidenciaService.obtenerHistorial(id));
    }

    // 7. Confirmar o ajustar la clasificación sugerida por la IA (Solo Admin)
    @PatchMapping("/{id}/clasificacion")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<IncidenciaResponseDTO> actualizarClasificacion(
            @PathVariable Long id,
            @Valid @RequestBody ClasificacionRequestDTO dto) {
        return ResponseEntity.ok(incidenciaService.actualizarClasificacion(id, dto));
    }
}