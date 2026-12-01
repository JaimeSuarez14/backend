package com.incidencia.backend.ia.service;

/**
 * Se lanza cuando la IA no puede procesar la solicitud y el respaldo local
 * está deshabilitado.
 */
public class IaNoDisponibleException extends RuntimeException {

  public IaNoDisponibleException(String message) {
    super(message);
  }

  public IaNoDisponibleException(String message, Throwable cause) {
    super(message, cause);
  }
}
