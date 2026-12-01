package com.incidencia.backend.dashboard.service;

import com.incidencia.backend.asignacion.entity.Asignacion;
import com.incidencia.backend.asignacion.repository.AsignacionRepository;
import com.incidencia.backend.categoria.entity.Categoria;
import com.incidencia.backend.ia.enums.OrigenAnalisis;
import com.incidencia.backend.ia.repository.AnalisisIaRepository;
import com.incidencia.backend.incidencia.entity.Incidencia;
import com.incidencia.backend.incidencia.enums.EstadoIncidencia;
import com.incidencia.backend.incidencia.enums.PrioridadIncidencia;
import com.incidencia.backend.incidencia.repository.IncidenciaRepository;
import com.incidencia.backend.notificacion.repository.NotificacionRepository;
import com.incidencia.backend.usuario.entity.Usuario;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DashboardServiceTest {

  private final IncidenciaRepository incidenciaRepository = mock(IncidenciaRepository.class);
  private final AsignacionRepository asignacionRepository = mock(AsignacionRepository.class);
  private final AnalisisIaRepository analisisIaRepository = mock(AnalisisIaRepository.class);
  private final NotificacionRepository notificacionRepository = mock(NotificacionRepository.class);

  private DashboardService service() {
    return new DashboardService(
        incidenciaRepository,
        asignacionRepository,
        analisisIaRepository,
        notificacionRepository);
  }

  @Test
  void calculaIndicadoresDeVolumetriaSlaEiaYAlertas() {
    OffsetDateTime ahora = OffsetDateTime.now();

    Incidencia pendiente = incidencia(1L, EstadoIncidencia.PENDIENTE,
        PrioridadIncidencia.ALTA, "Red y conectividad", ahora.minusHours(10), null, null);
    Incidencia asignada = incidencia(2L, EstadoIncidencia.ASIGNADA,
        PrioridadIncidencia.MEDIA, "Hardware", ahora.plusHours(20), null, null);
    Incidencia enProceso = incidencia(3L, EstadoIncidencia.EN_PROCESO,
        PrioridadIncidencia.CRITICA, "Hardware", ahora.minusHours(2), null, null);
    Incidencia resuelta = incidencia(4L, EstadoIncidencia.RESUELTA,
        PrioridadIncidencia.BAJA, "Software", ahora.minusHours(10),
        ahora.minusHours(48), ahora.minusHours(24));
    Incidencia cerrada = incidencia(5L, EstadoIncidencia.CERRADA,
        PrioridadIncidencia.MEDIA, "Red y conectividad", ahora.minusHours(10),
        ahora.minusHours(36), ahora.minusHours(24));

    when(incidenciaRepository.findAll())
        .thenReturn(List.of(pendiente, asignada, enProceso, resuelta, cerrada));
    when(asignacionRepository.findByActivoTrue())
        .thenReturn(List.of(asignacion(asignada, "Ana Técnica"), asignacion(enProceso, "Luis Soporte")));
    when(analisisIaRepository.count()).thenReturn(4L);
    when(analisisIaRepository.countByOrigen(OrigenAnalisis.OPENAI)).thenReturn(3L);
    when(notificacionRepository.count()).thenReturn(7L);
    when(notificacionRepository.countByLeidaFalse()).thenReturn(2L);

    var resumen = service().resumen();

    assertEquals(5, resumen.totalIncidencias());
    assertEquals(3, resumen.abiertas());
    assertEquals(2, resumen.resueltas());
    assertEquals(2, resumen.vencidas());
    assertEquals(1, resumen.sinAsignar());
    assertEquals(18.0, resumen.tiempoMedioResolucionHoras());
    assertEquals(40.0, resumen.tasaResolucion());
    assertEquals(4, resumen.analisisIa());
    assertEquals(3, resumen.analisisOpenAi());
    assertEquals(1, resumen.analisisHeuristicos());
    assertEquals(7, resumen.notificaciones());
    assertEquals(2, resumen.notificacionesNoLeidas());
    assertEquals(2, resumen.vencidasRecientes().size());
    assertEquals("INC-1", resumen.vencidasRecientes().get(0).codigo());
  }

  @Test
  void devuelveCerosCuandoNoHayIncidencias() {
    when(incidenciaRepository.findAll()).thenReturn(List.of());
    when(asignacionRepository.findByActivoTrue()).thenReturn(List.of());
    when(analisisIaRepository.count()).thenReturn(0L);
    when(analisisIaRepository.countByOrigen(OrigenAnalisis.OPENAI)).thenReturn(0L);
    when(notificacionRepository.count()).thenReturn(0L);
    when(notificacionRepository.countByLeidaFalse()).thenReturn(0L);

    var resumen = service().resumen();

    assertEquals(0, resumen.totalIncidencias());
    assertEquals(0.0, resumen.tasaResolucion());
    assertEquals(0.0, resumen.tiempoMedioResolucionHoras());
    assertEquals(0, resumen.vencidasRecientes().size());
    assertEquals(5, resumen.porEstado().size());
    assertEquals(4, resumen.porPrioridad().size());
  }

  private Incidencia incidencia(
      Long id,
      EstadoIncidencia estado,
      PrioridadIncidencia prioridad,
      String categoria,
      OffsetDateTime fechaLimite,
      OffsetDateTime fechaCreacion,
      OffsetDateTime fechaResolucion) {
    Incidencia incidencia = new Incidencia();
    incidencia.setId(id);
    incidencia.setCodigo("INC-" + id);
    incidencia.setTitulo("Incidencia " + id);
    incidencia.setEstado(estado);
    incidencia.setPrioridad(prioridad);
    incidencia.setCategoria(categoria(categoria));
    incidencia.setFechaLimite(fechaLimite);
    incidencia.setFechaCreacion(fechaCreacion != null ? fechaCreacion : OffsetDateTime.now().minusHours(1));
    incidencia.setFechaResolucion(fechaResolucion);
    return incidencia;
  }

  private Categoria categoria(String nombre) {
    Categoria categoria = new Categoria();
    categoria.setNombre(nombre);
    return categoria;
  }

  private Asignacion asignacion(Incidencia incidencia, String tecnico) {
    Usuario usuario = new Usuario();
    usuario.setNombre(tecnico);

    Asignacion asignacion = new Asignacion();
    asignacion.setIncidencia(incidencia);
    asignacion.setTecnico(usuario);
    asignacion.setActivo(true);
    return asignacion;
  }
}
