package com.incidencia.backend.incidencia.dto;

import com.incidencia.backend.incidencia.enums.PrioridadIncidencia;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record IncidenciaRequestDTO(
    @NotBlank String titulo,
    @NotBlank String descripcion,
    @NotNull Long categoriaId,
    PrioridadIncidencia prioridad // Opcional, si no viene, se pone MEDIA por defecto
) {
}