package com.incidencia.backend.usuario.dto.request;

import jakarta.validation.constraints.NotNull;

public record CambiarEstadoUsuarioRequest(

        @NotNull(message = "El estado es obligatorio")
        Boolean activo

) {
}