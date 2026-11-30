package com.incidencia.backend.historialIncidencia.dto;

import java.time.OffsetDateTime;

public record HistorialResponseDTO(
    OffsetDateTime fecha,
    String estadoAnterior,
    String estadoNuevo,
    String actorTipo,
    String usuarioNombre,
    String comentario
) {}