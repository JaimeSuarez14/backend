package com.incidencia.backend.ia.dto;

/**
 * Estado de la integración para que el frontend pueda mostrar si la IA
 * está operando con OpenAI o con el clasificador local.
 */
public record IaEstadoResponseDTO(
    boolean disponible,
    String modelo,
    String modo,
    boolean fallbackHabilitado) {
}
