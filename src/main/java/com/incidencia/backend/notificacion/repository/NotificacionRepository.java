package com.incidencia.backend.notificacion.repository;

import com.incidencia.backend.notificacion.entity.Notificacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

  List<Notificacion> findByIncidenciaIdOrderByFechaCreacionDesc(Long incidenciaId);

  Page<Notificacion> findAllByOrderByFechaCreacionDesc(Pageable pageable);

  List<Notificacion> findByLeidaFalse();

  long countByLeidaFalse();
}
