package com.incidencia.backend.auth.dto.response;

public record LoginResponse(
        String token,
        String tipo,
        long expiracion,
        UsuarioResponse usuario
) {
}