package com.incidencia.backend.auth.service;

import com.incidencia.backend.auth.dto.request.RegistroUsuarioRequest;
import com.incidencia.backend.auth.dto.response.UsuarioResponse;

import com.incidencia.backend.usuario.entity.Rol;
import com.incidencia.backend.usuario.entity.Usuario;

import com.incidencia.backend.usuario.repository.RolRepository;
import com.incidencia.backend.usuario.repository.UsuarioRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.incidencia.backend.auth.dto.request.LoginRequest;
import com.incidencia.backend.auth.dto.response.LoginResponse;
import com.incidencia.backend.auth.security.JwtService;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

  private final UsuarioRepository usuarioRepository;
  private final RolRepository rolRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;

  public AuthService(
      UsuarioRepository usuarioRepository,
      RolRepository rolRepository,
      PasswordEncoder passwordEncoder, JwtService jwtService) {
    this.usuarioRepository = usuarioRepository;
    this.rolRepository = rolRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
  }

  @Transactional
  public UsuarioResponse registrarUsuario(
      RegistroUsuarioRequest request) {

    // 1. Comprobar si el username ya existe
    if (usuarioRepository.existsByUsername(request.username())) {
      throw new IllegalArgumentException(
          "El nombre de usuario ya está registrado");
    }

    // 2. Comprobar si el correo ya existe
    if (usuarioRepository.existsByCorreo(request.correo())) {
      throw new IllegalArgumentException(
          "El correo electrónico ya está registrado");
    }

    // 3. Buscar el rol EMPLEADO
    Rol rol = rolRepository.findByNombre("EMPLEADO")
        .orElseThrow(() -> new IllegalStateException(
            "No existe el rol EMPLEADO en la base de datos"));

    // 4. Crear el usuario
    Usuario usuario = new Usuario();

    usuario.setNombre(request.nombre().trim());
    usuario.setUsername(request.username().trim());
    usuario.setCorreo(request.correo().trim().toLowerCase());
    usuario.setPasswordHash(
        passwordEncoder.encode(request.password()));

    usuario.setRol(rol);
    usuario.setActivo(true);

    // 5. Guardar en PostgreSQL
    Usuario usuarioGuardado = usuarioRepository.save(usuario);

    // 6. Devolver una respuesta segura
    return convertirAResponse(usuarioGuardado);
  }

  private UsuarioResponse convertirAResponse(Usuario usuario) {

    return new UsuarioResponse(
        usuario.getId(),
        usuario.getNombre(),
        usuario.getUsername(),
        usuario.getCorreo(),
        usuario.getRol().getNombre(),
        usuario.getActivo());
  }

  @Transactional(readOnly = true)
public LoginResponse iniciarSesion(LoginRequest request) {

    // 1. Buscar usuario por username
    Usuario usuario = usuarioRepository
            .findByUsername(request.username().trim())
            .orElseThrow(() ->
                    new BadCredentialsException(
                            "Usuario o contraseña incorrectos"
                    )
            );

    // 2. Verificar si está activo
    if (!Boolean.TRUE.equals(usuario.getActivo())) {
        throw new BadCredentialsException(
                "Usuario o contraseña incorrectos"
        );
    }

    // 3. Verificar contraseña mediante BCrypt
    if (!passwordEncoder.matches(
            request.password(),
            usuario.getPasswordHash()
    )) {
        throw new BadCredentialsException(
                "Usuario o contraseña incorrectos"
        );
    }

    // 4. Generar JWT
    String token = jwtService.generarToken(usuario);

    // 5. Preparar información del usuario
    UsuarioResponse usuarioResponse = convertirAResponse(usuario);

    // 6. Devolver respuesta
    return new LoginResponse(
            token,
            "Bearer",
            86400000,
            usuarioResponse
    );
}
}