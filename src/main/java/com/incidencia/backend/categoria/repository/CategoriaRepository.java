package com.incidencia.backend.categoria.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.incidencia.backend.categoria.entity.Categoria;

public interface CategoriaRepository
    extends JpaRepository<Categoria, Long> {

  Optional<Categoria> findByNombreIgnoreCase(String nombre);

  boolean existsByNombreIgnoreCase(String nombre);

  boolean existsByNombreIgnoreCaseAndIdNot(
      String nombre,
      Long id);

  List<Categoria> findByActivoTrueOrderByNombreAsc();

  List<Categoria> findAllByOrderByNombreAsc();
}