package com.incidencia.backend.auth.dto.response;

public record UsuarioResponse(
    Long id,
    String nombre,
    String username,
    String correo,
    String rol,
    Boolean activo) {

}
