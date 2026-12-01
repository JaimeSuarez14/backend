package com.incidencia.backend.dashboard.dto;

/**
 * Conteo genérico usado por los gráficos del tablero (estado, prioridad o
 * categoría).
 */
public record ConteoDTO(String clave, long total) {
}
