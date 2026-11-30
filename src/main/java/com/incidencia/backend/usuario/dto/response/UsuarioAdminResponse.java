package com.incidencia.backend.usuario.dto.response;

import com.incidencia.backend.usuario.entity.Usuario;

public record UsuarioAdminResponse(
    Long id,
    String nombre,
    String username,
    String correo,
    String rol,
    Boolean activo) {

  public static UsuarioAdminResponse desdeEntidad(Usuario usuario) {
    return new UsuarioAdminResponse(
        usuario.getId(),
        usuario.getNombre(),
        usuario.getUsername(),
        usuario.getCorreo(),
        usuario.getRol().getNombre(),
        usuario.getActivo());
  }
}