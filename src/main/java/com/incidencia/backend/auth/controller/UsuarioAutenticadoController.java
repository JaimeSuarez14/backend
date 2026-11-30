package com.incidencia.backend.auth.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class UsuarioAutenticadoController {

  @GetMapping("/perfil")
  public Map<String, Object> obtenerPerfil(
      Authentication authentication) {
    if (authentication == null) {
      return Map.of("error", "no autenticado");
    }

    return Map.of(
        "username", authentication.getName(),
        "autoridades", authentication.getAuthorities());
  }
}