package com.incidencia.backend.auth.security;

import com.incidencia.backend.usuario.entity.Usuario;
import com.incidencia.backend.usuario.repository.UsuarioRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

  private final JwtService jwtService;
  private final UsuarioRepository usuarioRepository;

  public JwtAuthenticationFilter(JwtService jwtService, UsuarioRepository usuarioRepository) {
    this.jwtService = jwtService;
    this.usuarioRepository = usuarioRepository;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request,
                                  HttpServletResponse response,
                                  FilterChain filterChain) throws ServletException, IOException {

    String authorizationHeader = request.getHeader("Authorization");
    log.info(">>> {} {} | Authorization: {}",
        request.getMethod(), request.getRequestURI(),
        authorizationHeader == null ? "null" : "Bearer ***");

    if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
      log.info("Sin Bearer token, paso sin autenticar");
      filterChain.doFilter(request, response);
      return;
    }

    String token = authorizationHeader.substring(7);

    try {
      if (!jwtService.esTokenValido(token)) {
        log.warn("Token NO válido (expirado o firma incorrecta)");
        filterChain.doFilter(request, response);
        return;
      }

      String username = jwtService.obtenerUsername(token);
      log.info("Token válido para username={}", username);

      if (SecurityContextHolder.getContext().getAuthentication() == null) {

        Usuario usuario = usuarioRepository.findByUsername(username).orElse(null);

        if (usuario == null) {
          log.warn("Usuario '{}' NO existe en la BD", username);
        } else {
          log.info("Usuario encontrado. activo={}", usuario.getActivo());
          if (Boolean.TRUE.equals(usuario.getActivo())) {
            String autoridad = "ROLE_" + usuario.getRol().getNombre();
            var authorities = List.of(new SimpleGrantedAuthority(autoridad));
            var authentication = new UsernamePasswordAuthenticationToken(
                usuario.getUsername(), null, authorities);
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            log.info("Autenticado '{}' con authorities {}", username, authorities);
          } else {
            log.warn("Usuario '{}' está INACTIVO (activo={}) → no se autentica",
                username, usuario.getActivo());
          }
        }
      } else {
        log.info("Ya había autenticación en el contexto, no se sobreescribe");
      }

    } catch (Exception ex) {
      log.error("Error procesando JWT: {}", ex.getMessage(), ex);
      SecurityContextHolder.clearContext();
    }

    filterChain.doFilter(request, response);
  }
}