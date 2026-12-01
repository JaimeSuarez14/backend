package com.incidencia.backend.asignacion.repository;

import com.incidencia.backend.asignacion.entity.Asignacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AsignacionRepository extends JpaRepository<Asignacion, Long> {
  // Para encontrar quién tiene asignada actualmente la incidencia
  Optional<Asignacion> findByIncidenciaIdAndActivoTrue(Long incidenciaId);

  // Asignaciones vigentes, usadas por el tablero para evitar consultas N+1
  List<Asignacion> findByActivoTrue();
}