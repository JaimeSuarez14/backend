package com.incidencia.backend.incidencia.dto;

import com.incidencia.backend.incidencia.enums.PrioridadIncidencia;
import jakarta.validation.constraints.NotNull;

/**
 * Permite al administrador confirmar o ajustar la clasificación sugerida
 * por la IA.
 */
public record ClasificacionRequestDTO(
    @NotNull(message = "La categoría es obligatoria") Long categoriaId,
    @NotNull(message = "La prioridad es obligatoria") PrioridadIncidencia prioridad) {
}
