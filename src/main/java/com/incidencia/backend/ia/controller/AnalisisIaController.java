package com.incidencia.backend.ia.controller;

import com.incidencia.backend.ia.dto.AnalisisIaResponseDTO;
import com.incidencia.backend.ia.service.AnalisisIaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/incidencias/{incidenciaId}/analisis-ia")
@RequiredArgsConstructor
public class AnalisisIaController {

  private final AnalisisIaService analisisIaService;

  /**
   * Devuelve el último análisis guardado. 204 si la incidencia aún no tiene
   * ningún análisis generado.
   */
  @GetMapping
  @PreAuthorize("hasAnyRole('EMPLEADO', 'TECNICO', 'ADMIN')")
  public ResponseEntity<AnalisisIaResponseDTO> ultimo(@PathVariable Long incidenciaId) {
    return analisisIaService.ultimoAnalisis(incidenciaId)
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.noContent().build());
  }

  /**
   * Genera y guarda un nuevo análisis para la incidencia.
   */
  @PostMapping
  @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
  public ResponseEntity<AnalisisIaResponseDTO> analizar(@PathVariable Long incidenciaId) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(analisisIaService.analizarIncidencia(incidenciaId));
  }
}
