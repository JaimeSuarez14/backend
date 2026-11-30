package com.incidencia.backend.incidencia.repository;

import com.incidencia.backend.incidencia.entity.Incidencia;
import com.incidencia.backend.incidencia.enums.EstadoIncidencia;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IncidenciaRepository extends JpaRepository<Incidencia, Long> {
    Optional<Incidencia> findByCodigo(String codigo);
    boolean existsByCodigo(String codigo);
    // Para el dashboard y listados
    List<Incidencia> findByEstado(EstadoIncidencia estado);
}