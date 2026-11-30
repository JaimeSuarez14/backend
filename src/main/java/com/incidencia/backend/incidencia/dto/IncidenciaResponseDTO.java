package com.incidencia.backend.incidencia.dto;

import java.time.OffsetDateTime;

public record IncidenciaResponseDTO(
    Long id,
    String codigo,
    String titulo,
    String descripcion,
    String estado,
    String prioridad,
    String categoria,
    String creador,
    OffsetDateTime fechaCreacion,
    OffsetDateTime fechaLimite,
    String tecnicoAsignado // Extraído de la tabla asignacion

) {

}
