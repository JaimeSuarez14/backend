package com.incidencia.backend.dashboard.service;

import com.incidencia.backend.asignacion.repository.AsignacionRepository;
import com.incidencia.backend.dashboard.dto.ConteoDTO;
import com.incidencia.backend.dashboard.dto.DashboardResumenDTO;
import com.incidencia.backend.dashboard.dto.IncidenciaVencidaDTO;
import com.incidencia.backend.ia.enums.OrigenAnalisis;
import com.incidencia.backend.ia.repository.AnalisisIaRepository;
import com.incidencia.backend.incidencia.entity.Incidencia;
import com.incidencia.backend.incidencia.enums.EstadoIncidencia;
import com.incidencia.backend.incidencia.enums.PrioridadIncidencia;
import com.incidencia.backend.incidencia.repository.IncidenciaRepository;
import com.incidencia.backend.notificacion.repository.NotificacionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Calcula los indicadores del tablero a partir de las incidencias, el uso de IA
 * y las alertas registradas por el bot.
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

  private static final Set<EstadoIncidencia> ABIERTAS = Set.of(
      EstadoIncidencia.PENDIENTE,
      EstadoIncidencia.ASIGNADA,
      EstadoIncidencia.EN_PROCESO);

  private static final Set<EstadoIncidencia> RESUELTAS = Set.of(
      EstadoIncidencia.RESUELTA,
      EstadoIncidencia.CERRADA);

  private final IncidenciaRepository incidenciaRepository;
  private final AsignacionRepository asignacionRepository;
  private final AnalisisIaRepository analisisIaRepository;
  private final NotificacionRepository notificacionRepository;

  @Transactional(readOnly = true)
  public DashboardResumenDTO resumen() {
    OffsetDateTime ahora = OffsetDateTime.now();
    List<Incidencia> incidencias = incidenciaRepository.findAll();

    Map<Long, String> tecnicos = asignacionRepository.findByActivoTrue().stream()
        .collect(Collectors.toMap(
            asignacion -> asignacion.getIncidencia().getId(),
            asignacion -> asignacion.getTecnico().getNombre(),
            (primero, segundo) -> primero));

    long abiertas = incidencias.stream().filter(i -> ABIERTAS.contains(i.getEstado())).count();
    long resueltas = incidencias.stream().filter(i -> RESUELTAS.contains(i.getEstado())).count();
    long sinAsignar = incidencias.stream()
        .filter(i -> ABIERTAS.contains(i.getEstado()))
        .filter(i -> !tecnicos.containsKey(i.getId()))
        .count();

    List<Incidencia> vencidas = incidencias.stream()
        .filter(i -> ABIERTAS.contains(i.getEstado()))
        .filter(i -> i.getFechaLimite() != null && i.getFechaLimite().isBefore(ahora))
        .sorted(Comparator.comparing(Incidencia::getFechaLimite))
        .toList();

    List<IncidenciaVencidaDTO> vencidasRecientes = vencidas.stream()
        .limit(5)
        .map(i -> new IncidenciaVencidaDTO(
            i.getId(),
            i.getCodigo(),
            i.getTitulo(),
            i.getEstado().name(),
            i.getPrioridad().name(),
            nombreCategoria(i),
            tecnicos.getOrDefault(i.getId(), "Sin asignar"),
            i.getFechaLimite(),
            Math.max(1, ChronoUnit.HOURS.between(i.getFechaLimite(), ahora))))
        .toList();

    double tiempoMedio = incidencias.stream()
        .filter(i -> i.getFechaResolucion() != null && i.getFechaCreacion() != null)
        .mapToDouble(i -> Duration.between(i.getFechaCreacion(), i.getFechaResolucion()).toMinutes() / 60.0)
        .average()
        .orElse(0.0);

    long analisisIa = analisisIaRepository.count();
    long analisisOpenAi = analisisIaRepository.countByOrigen(OrigenAnalisis.OPENAI);

    return new DashboardResumenDTO(
        incidencias.size(),
        abiertas,
        resueltas,
        vencidas.size(),
        sinAsignar,
        redondear(tiempoMedio),
        incidencias.isEmpty() ? 0.0 : redondear(resueltas * 100.0 / incidencias.size()),
        analisisIa,
        analisisOpenAi,
        Math.max(0, analisisIa - analisisOpenAi),
        notificacionRepository.count(),
        notificacionRepository.countByLeidaFalse(),
        contarPorEstado(incidencias),
        contarPorPrioridad(incidencias),
        contarPorCategoria(incidencias),
        vencidasRecientes);
  }

  private List<ConteoDTO> contarPorEstado(List<Incidencia> incidencias) {
    Map<EstadoIncidencia, Long> conteos = new EnumMap<>(EstadoIncidencia.class);
    for (EstadoIncidencia estado : EstadoIncidencia.values()) {
      conteos.put(estado, 0L);
    }
    incidencias.forEach(i -> conteos.merge(i.getEstado(), 1L, Long::sum));
    return conteos.entrySet().stream()
        .map(entrada -> new ConteoDTO(entrada.getKey().name(), entrada.getValue()))
        .toList();
  }

  private List<ConteoDTO> contarPorPrioridad(List<Incidencia> incidencias) {
    Map<PrioridadIncidencia, Long> conteos = new EnumMap<>(PrioridadIncidencia.class);
    for (PrioridadIncidencia prioridad : PrioridadIncidencia.values()) {
      conteos.put(prioridad, 0L);
    }
    incidencias.forEach(i -> conteos.merge(i.getPrioridad(), 1L, Long::sum));
    return conteos.entrySet().stream()
        .map(entrada -> new ConteoDTO(entrada.getKey().name(), entrada.getValue()))
        .toList();
  }

  private List<ConteoDTO> contarPorCategoria(List<Incidencia> incidencias) {
    Map<String, Long> conteos = new HashMap<>();
    incidencias.forEach(i -> conteos.merge(nombreCategoria(i), 1L, Long::sum));

    return conteos.entrySet().stream()
        .sorted(Map.Entry.<String, Long>comparingByValue().reversed()
            .thenComparing(Map.Entry.comparingByKey()))
        .collect(Collectors.toMap(
            Map.Entry::getKey,
            Map.Entry::getValue,
            (primero, segundo) -> primero,
            LinkedHashMap::new))
        .entrySet().stream()
        .map(entrada -> new ConteoDTO(entrada.getKey(), entrada.getValue()))
        .toList();
  }

  private String nombreCategoria(Incidencia incidencia) {
    return incidencia.getCategoria() != null
        ? incidencia.getCategoria().getNombre()
        : "Sin categoría";
  }

  private double redondear(double valor) {
    return Math.round(valor * 10.0) / 10.0;
  }
}
