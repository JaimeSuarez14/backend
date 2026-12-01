package com.incidencia.backend.ia.enums;

/**
 * Indica de dónde provino la sugerencia: el modelo de OpenAI o el
 * clasificador local de respaldo (reglas).
 */
public enum OrigenAnalisis {
  OPENAI,
  HEURISTICO
}
