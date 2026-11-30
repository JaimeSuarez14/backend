package com.incidencia.backend.historialIncidencia.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.incidencia.backend.historialIncidencia.entity.HistorialIncidencia;

public interface HistorialIncidenciaRepository extends JpaRepository<HistorialIncidencia, Long> {
  List<HistorialIncidencia> findByIncidenciaIdOrderByFechaDesc(Long incidenciaId);

}