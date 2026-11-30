package com.incidencia.backend.categoria.controller;

import com.incidencia.backend.categoria.dto.CategoriaRequestDTO;
import com.incidencia.backend.categoria.dto.CategoriaResponseDTO;
import com.incidencia.backend.categoria.service.CategoriaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categorias")
@CrossOrigin(origins = "*")
public class CategoriaController {

  private final CategoriaService categoriaService;

  public CategoriaController(CategoriaService categoriaService) {
    this.categoriaService = categoriaService;
  }

  @GetMapping
  public ResponseEntity<List<CategoriaResponseDTO>> listar(
      @RequestParam(required = false, defaultValue = "false") boolean soloActivas) {
    List<CategoriaResponseDTO> categorias = categoriaService.listarTodas(soloActivas);
    return ResponseEntity.ok(categorias);
  }

  @GetMapping("/{id}")
  public ResponseEntity<CategoriaResponseDTO> buscarPorId(@PathVariable Long id) {
    CategoriaResponseDTO categoria = categoriaService.buscarPorId(id);
    return ResponseEntity.ok(categoria);
  }

  @PostMapping
  public ResponseEntity<CategoriaResponseDTO> crear(@Valid @RequestBody CategoriaRequestDTO request) {
    CategoriaResponseDTO nuevaCategoria = categoriaService.crear(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(nuevaCategoria);
  }

  @PutMapping("/{id}")
  public ResponseEntity<CategoriaResponseDTO> actualizar(
      @PathVariable Long id,
      @Valid @RequestBody CategoriaRequestDTO request) {
    CategoriaResponseDTO categoriaActualizada = categoriaService.actualizar(id, request);
    return ResponseEntity.ok(categoriaActualizada);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> eliminar(@PathVariable Long id) {
    categoriaService.eliminar(id);
    return ResponseEntity.noContent().build();
  }
}