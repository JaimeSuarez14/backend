package com.incidencia.backend.dashboard.dto;

import java.time.OffsetDateTime;

/** Incidencia abierta que ya superó su tiempo máximo de atención (SLA). */
public record IncidenciaVencidaDTO(
    Long id,
    String codigo,
    String titulo,
    String estado,
    String prioridad,
    String categoria,
    String tecnico,
    OffsetDateTime fechaLimite,
    long horasVencidas) {
}
