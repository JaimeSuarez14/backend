package com.incidencia.backend.ia.controller;

import com.incidencia.backend.ia.config.OpenAiProperties;
import com.incidencia.backend.ia.dto.AnalisisIaRequestDTO;
import com.incidencia.backend.ia.dto.AnalisisIaResponseDTO;
import com.incidencia.backend.ia.dto.IaEstadoResponseDTO;
import com.incidencia.backend.ia.service.AnalisisIaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ia")
@RequiredArgsConstructor
public class IaController {

  private final AnalisisIaService analisisIaService;
  private final OpenAiProperties properties;

  /**
   * Analiza una descripción sin persistirla. Permite al formulario de creación
   * sugerir categoría y prioridad antes de guardar la incidencia.
   */
  @PostMapping("/analizar")
  @PreAuthorize("hasAnyRole('EMPLEADO', 'TECNICO', 'ADMIN')")
  public ResponseEntity<AnalisisIaResponseDTO> analizar(
      @Valid @RequestBody AnalisisIaRequestDTO dto) {
    return ResponseEntity.ok(analisisIaService.analizar(dto));
  }

  @GetMapping("/estado")
  @PreAuthorize("hasAnyRole('EMPLEADO', 'TECNICO', 'ADMIN')")
  public IaEstadoResponseDTO estado() {
    boolean disponible = properties.isConfigurada();
    return new IaEstadoResponseDTO(
        disponible,
        disponible ? properties.getModel() : "reglas-locales",
        disponible ? "OPENAI" : "HEURISTICO",
        properties.isFallbackEnabled());
  }
}
