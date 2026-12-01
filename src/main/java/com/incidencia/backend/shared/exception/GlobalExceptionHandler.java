package com.incidencia.backend.shared.exception;

import com.incidencia.backend.ia.service.IaNoDisponibleException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.security.authentication.BadCredentialsException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<Map<String, String>> manejarConflicto(
                        IllegalArgumentException ex) {
                return ResponseEntity
                                .status(HttpStatus.CONFLICT)
                                .body(Map.of("mensaje", ex.getMessage()));
        }

        @ExceptionHandler(IllegalStateException.class)
        public ResponseEntity<Map<String, String>> manejarEstado(
                        IllegalStateException ex) {
                return ResponseEntity
                                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .body(Map.of("mensaje", ex.getMessage()));
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<Map<String, String>> manejarValidaciones(
                        MethodArgumentNotValidException ex) {

                String mensaje = ex.getBindingResult()
                                .getFieldErrors()
                                .stream()
                                .map(error -> error.getDefaultMessage())
                                .findFirst()
                                .orElse("Los datos enviados no son válidos");

                return ResponseEntity
                                .badRequest()
                                .body(Map.of("mensaje", mensaje));
        }

        @ExceptionHandler(BadCredentialsException.class)
        public ResponseEntity<Map<String, String>> manejarCredenciales(
                        BadCredentialsException ex) {
                return ResponseEntity
                                .status(HttpStatus.UNAUTHORIZED)
                                .body(Map.of(
                                                "mensaje",
                                                "Usuario o contraseña incorrectos"));
        }

        @ExceptionHandler(ResourceNotFoundException.class)
        public ResponseEntity<Map<String, Object>> manejarRecursoNoEncontrado(
                        ResourceNotFoundException ex) {

                Map<String, Object> respuesta = new HashMap<>();

                respuesta.put("status", 404);
                respuesta.put("error", "Not Found");
                respuesta.put("mensaje", ex.getMessage());
                respuesta.put("timestamp", LocalDateTime.now());

                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body(respuesta);
        }

        @ExceptionHandler(IaNoDisponibleException.class)
        public ResponseEntity<Map<String, Object>> manejarIaNoDisponible(
                        IaNoDisponibleException ex) {

                Map<String, Object> respuesta = new HashMap<>();

                respuesta.put("status", 503);
                respuesta.put("error", "Service Unavailable");
                respuesta.put("mensaje", ex.getMessage());
                respuesta.put("timestamp", LocalDateTime.now());

                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                                .body(respuesta);
        }
}