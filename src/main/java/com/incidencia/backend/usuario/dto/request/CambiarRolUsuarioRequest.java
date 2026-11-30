package com.incidencia.backend.usuario.dto.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambiarRolUsuarioRequest(

        @NotBlank(message = "El rol es obligatorio")
        @Size(max = 50, message = "El nombre del rol es demasiado largo")
        String rol

) {
}