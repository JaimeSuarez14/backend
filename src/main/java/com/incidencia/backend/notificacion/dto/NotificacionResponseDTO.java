package com.incidencia.backend.notificacion.dto;

import com.incidencia.backend.notificacion.enums.CanalNotificacion;
import com.incidencia.backend.notificacion.enums.TipoNotificacion;

import java.time.OffsetDateTime;

public record NotificacionResponseDTO(
    Long id,
    Long incidenciaId,
    String incidenciaCodigo,
    Long destinatarioId,
    String destinatarioNombre,
    TipoNotificacion tipo,
    CanalNotificacion canal,
    String mensaje,
    Boolean leida,
    OffsetDateTime fechaCreacion) {
}
