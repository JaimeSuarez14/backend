package com.incidencia.backend.usuario.service;

import com.incidencia.backend.shared.exception.ResourceNotFoundException;
import com.incidencia.backend.usuario.dto.request.ActualizarUsuarioRequest;
import com.incidencia.backend.usuario.dto.response.UsuarioAdminResponse;
import com.incidencia.backend.usuario.entity.Rol;
import com.incidencia.backend.usuario.entity.Usuario;
import com.incidencia.backend.usuario.repository.RolRepository;
import com.incidencia.backend.usuario.repository.UsuarioRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UsuarioAdminService {

  private final UsuarioRepository usuarioRepository;
      private final RolRepository rolRepository;


  public UsuarioAdminService(UsuarioRepository usuarioRepository, RolRepository rolRepository) {
    this.usuarioRepository = usuarioRepository;
    this.rolRepository = rolRepository;
  }

  public Page<UsuarioAdminResponse> listarUsuarios(
      String q,
      Pageable pageable) {

    Page<Usuario> usuarios;

    if (q == null || q.isBlank()) {
      usuarios = usuarioRepository.findAll(pageable);
    } else {
      usuarios = usuarioRepository.buscarUsuarios(
          q.trim(),
          pageable);
    }

    return usuarios.map(UsuarioAdminResponse::desdeEntidad);
  }

  public UsuarioAdminResponse obtenerUsuarioPorId(Long id) {

    Usuario usuario = usuarioRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException(
            "No se encontró un usuario con el ID: " + id));

    return UsuarioAdminResponse.desdeEntidad(usuario);
  }



    // 3. ACTUALIZAR DATOS PERSONALES

    @Transactional
    public UsuarioAdminResponse actualizarUsuario(
            Long id,
            ActualizarUsuarioRequest request
    ) {

        Usuario usuario = buscarUsuario(id);

        String username = request.username().trim();
        String correo = request.correo().trim().toLowerCase();

        if (usuarioRepository.existsByUsernameAndIdNot(username, id)) {
            throw new IllegalArgumentException(
                    "El username ya está registrado por otro usuario"
            );
        }

        if (usuarioRepository.existsByCorreoAndIdNot(correo, id)) {
            throw new IllegalArgumentException(
                    "El correo ya está registrado por otro usuario"
            );
        }

        usuario.setNombre(request.nombre().trim());
        usuario.setUsername(username);
        usuario.setCorreo(correo);

        Usuario usuarioActualizado = usuarioRepository.save(usuario);

        return UsuarioAdminResponse.desdeEntidad(usuarioActualizado);
    }

    // 4. ACTIVAR O DESACTIVAR USUARIO

    @Transactional
    public UsuarioAdminResponse cambiarEstadoUsuario(
            Long id,
            Boolean activo
    ) {

        Usuario usuario = buscarUsuario(id);

        usuario.setActivo(activo);

        Usuario usuarioActualizado = usuarioRepository.save(usuario);

        return UsuarioAdminResponse.desdeEntidad(usuarioActualizado);
    }

    // 5. CAMBIAR ROL DEL USUARIO

    @Transactional
    public UsuarioAdminResponse cambiarRolUsuario(
            Long id,
            String nombreRol
    ) {

        Usuario usuario = buscarUsuario(id);

        String nombre = nombreRol.trim().toUpperCase();

        Rol rol = rolRepository.findByNombre(nombre)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe el rol: " + nombre
                ));

        usuario.setRol(rol);

        Usuario usuarioActualizado = usuarioRepository.save(usuario);

        return UsuarioAdminResponse.desdeEntidad(usuarioActualizado);
    }

    // MÉTODO AUXILIAR

    private Usuario buscarUsuario(Long id) {

        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No se encontró un usuario con el ID: " + id
                ));
    }
}