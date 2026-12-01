package com.incidencia.backend.notificacion.controller;

import com.incidencia.backend.notificacion.dto.NotificacionRequestDTO;
import com.incidencia.backend.notificacion.dto.NotificacionResponseDTO;
import com.incidencia.backend.notificacion.service.NotificacionService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class NotificacionController {

  private final NotificacionService notificacionService;

  /** Endpoint usado por el bot RPA para registrar una alerta. */
  @PostMapping("/incidencias/{id}/notificaciones")
  @PreAuthorize("hasAnyRole('BOT', 'ADMIN')")
  public ResponseEntity<NotificacionResponseDTO> registrar(
      @PathVariable Long id,
      @Valid @RequestBody NotificacionRequestDTO dto) {
    return new ResponseEntity<>(notificacionService.registrar(id, dto), HttpStatus.CREATED);
  }

  @GetMapping("/incidencias/{id}/notificaciones")
  @PreAuthorize("hasAnyRole('EMPLEADO', 'TECNICO', 'ADMIN', 'BOT')")
  public ResponseEntity<List<NotificacionResponseDTO>> listarPorIncidencia(@PathVariable Long id) {
    return ResponseEntity.ok(notificacionService.listarPorIncidencia(id));
  }

  @GetMapping("/notificaciones")
  @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
  public ResponseEntity<Page<NotificacionResponseDTO>> listarRecientes(
      @PageableDefault(size = 20, sort = "fechaCreacion", direction = Sort.Direction.DESC) Pageable pageable) {
    return ResponseEntity.ok(notificacionService.listarRecientes(pageable));
  }

  @GetMapping("/notificaciones/no-leidas")
  @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
  public ResponseEntity<Map<String, Long>> contarNoLeidas() {
    return ResponseEntity.ok(Map.of("total", notificacionService.contarNoLeidas()));
  }

  @PatchMapping("/notificaciones/{id}/leida")
  @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
  public ResponseEntity<NotificacionResponseDTO> marcarLeida(@PathVariable Long id) {
    return ResponseEntity.ok(notificacionService.marcarLeida(id));
  }

  @PatchMapping("/notificaciones/leidas")
  @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
  public ResponseEntity<Map<String, Long>> marcarTodasLeidas() {
    return ResponseEntity.ok(Map.of("actualizadas", notificacionService.marcarTodasLeidas()));
  }
}
