package com.incidencia.backend.usuario.controller;

import com.incidencia.backend.usuario.dto.request.ActualizarUsuarioRequest;
import com.incidencia.backend.usuario.dto.request.CambiarEstadoUsuarioRequest;
import com.incidencia.backend.usuario.dto.request.CambiarRolUsuarioRequest;
import com.incidencia.backend.usuario.dto.response.UsuarioAdminResponse;
import com.incidencia.backend.usuario.service.UsuarioAdminService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Sort;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/usuarios")
public class UsuarioAdminController {

  private final UsuarioAdminService usuarioAdminService;

  public UsuarioAdminController(
      UsuarioAdminService usuarioAdminService) {
    this.usuarioAdminService = usuarioAdminService;
  }

  @GetMapping
  public Page<UsuarioAdminResponse> listarUsuarios(

      @RequestParam(required = false, defaultValue = "") String q,

      @PageableDefault(page = 0, size = 10, sort = "id", direction = Sort.Direction.DESC) Pageable pageable

  ) {

    return usuarioAdminService.listarUsuarios(q, pageable);
  }

  @GetMapping("/{id}")
  public UsuarioAdminResponse obtenerUsuarioPorId(
      @PathVariable Long id) {
    return usuarioAdminService.obtenerUsuarioPorId(id);
  }

    
    // 3. ACTUALIZAR DATOS PERSONALES

    @PutMapping("/{id}")
    public ResponseEntity<UsuarioAdminResponse> actualizarUsuario(

            @PathVariable Long id,

            @Valid @RequestBody
            ActualizarUsuarioRequest request

    ) {

        return ResponseEntity.ok(
                usuarioAdminService.actualizarUsuario(id, request)
        );
    }

    // 4. ACTIVAR O DESACTIVAR USUARIO

    @PatchMapping("/{id}/estado")
    public ResponseEntity<UsuarioAdminResponse> cambiarEstadoUsuario(

            @PathVariable Long id,

            @Valid @RequestBody
            CambiarEstadoUsuarioRequest request

    ) {

        return ResponseEntity.ok(
                usuarioAdminService.cambiarEstadoUsuario(
                        id,
                        request.activo()
                )
        );
    }

    // 5. CAMBIAR ROL

    @PatchMapping("/{id}/rol")
    public ResponseEntity<UsuarioAdminResponse> cambiarRolUsuario(

            @PathVariable Long id,

            @Valid @RequestBody
            CambiarRolUsuarioRequest request

    ) {

        return ResponseEntity.ok(
                usuarioAdminService.cambiarRolUsuario(
                        id,
                        request.rol()
                )
        );
    }

}