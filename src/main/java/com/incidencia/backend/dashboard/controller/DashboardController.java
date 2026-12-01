package com.incidencia.backend.dashboard.controller;

import com.incidencia.backend.dashboard.dto.DashboardResumenDTO;
import com.incidencia.backend.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

  private final DashboardService dashboardService;

  /** Indicadores operativos para técnicos y administradores. */
  @GetMapping("/resumen")
  @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
  public ResponseEntity<DashboardResumenDTO> resumen() {
    return ResponseEntity.ok(dashboardService.resumen());
  }
}
