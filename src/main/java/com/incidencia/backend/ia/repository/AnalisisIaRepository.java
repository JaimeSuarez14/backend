package com.incidencia.backend.ia.repository;

import com.incidencia.backend.ia.entity.AnalisisIa;
import com.incidencia.backend.ia.enums.OrigenAnalisis;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AnalisisIaRepository extends JpaRepository<AnalisisIa, Long> {

  Optional<AnalisisIa> findFirstByIncidencia_IdOrderByFechaCreacionDesc(Long incidenciaId);

  long countByOrigen(OrigenAnalisis origen);
}
