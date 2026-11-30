package com.incidencia.backend.usuario.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ActualizarUsuarioRequest(

    @NotBlank(message = "El nombre es obligatorio") @Size(max = 150, message = "El nombre es demasiado largo") String nombre,

    @NotBlank(message = "El username es obligatorio") @Size(max = 100, message = "El username es demasiado largo") String username,

    @NotBlank(message = "El correo es obligatorio") @Email(message = "El correo no tiene un formato válido") @Size(max = 150, message = "El correo es demasiado largo") String correo

) {
}