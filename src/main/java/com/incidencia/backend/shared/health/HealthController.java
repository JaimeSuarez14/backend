package com.incidencia.backend.shared.health;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Endpoint mínimo de salud usado por Docker y por el pipeline para saber si la
 * aplicación terminó de arrancar.
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

  @GetMapping
  public ResponseEntity<Map<String, String>> estado() {
    return ResponseEntity.ok(Map.of("status", "UP"));
  }
}
