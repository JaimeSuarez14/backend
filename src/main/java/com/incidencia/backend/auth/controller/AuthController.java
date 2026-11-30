package com.incidencia.backend.auth.controller;

import com.incidencia.backend.auth.dto.request.RegistroUsuarioRequest;
import com.incidencia.backend.auth.dto.response.UsuarioResponse;
import com.incidencia.backend.auth.service.AuthService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.incidencia.backend.auth.dto.request.LoginRequest;
import com.incidencia.backend.auth.dto.response.LoginResponse;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  @PostMapping("/registro")
  public ResponseEntity<UsuarioResponse> registrar(
      @Valid @RequestBody RegistroUsuarioRequest request) {

    UsuarioResponse respuesta = authService.registrarUsuario(request);

    return ResponseEntity
        .status(HttpStatus.CREATED)
        .body(respuesta);
  }

  @PostMapping("/login")
  public ResponseEntity<LoginResponse> iniciarSesion(
      @Valid @RequestBody LoginRequest request) {

    LoginResponse respuesta = authService.iniciarSesion(request);

    return ResponseEntity.ok(respuesta);
  }
}