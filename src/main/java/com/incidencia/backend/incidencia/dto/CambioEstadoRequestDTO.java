package com.incidencia.backend.incidencia.dto;

import com.incidencia.backend.incidencia.enums.EstadoIncidencia;
import jakarta.validation.constraints.NotNull;

public record CambioEstadoRequestDTO(
    @NotNull(message = "El nuevo estado es obligatorio")
    EstadoIncidencia nuevoEstado,
    
    String comentario // Opcional, para que el técnico detalle qué hizo
) {}