package com.incidencia.backend.notificacion.dto;

import com.incidencia.backend.notificacion.enums.CanalNotificacion;
import com.incidencia.backend.notificacion.enums.TipoNotificacion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Petición enviada por el bot RPA para registrar una alerta.
 */
public record NotificacionRequestDTO(
    @NotNull(message = "El tipo de notificación es obligatorio") TipoNotificacion tipo,

    CanalNotificacion canal,

    @NotBlank(message = "El mensaje es obligatorio")
    @Size(max = 2000, message = "El mensaje no puede superar los 2000 caracteres")
    String mensaje,

    /** Si se omite, se usa el técnico activo de la incidencia. */
    Long destinatarioId) {
}
