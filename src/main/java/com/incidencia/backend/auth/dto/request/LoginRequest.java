package com.incidencia.backend.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
    @NotBlank(message = "El username es obligatorio") String username,

    @NotBlank(message = "La contraseña es obligatoria") @Size(max = 72, message = "La contraseña supera el máximo permitido") String password

) {
}
