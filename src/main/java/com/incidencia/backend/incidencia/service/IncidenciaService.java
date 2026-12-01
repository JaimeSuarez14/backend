package com.incidencia.backend.incidencia.service;

import com.incidencia.backend.incidencia.dto.CambioEstadoRequestDTO;
import com.incidencia.backend.incidencia.dto.ClasificacionRequestDTO;
import com.incidencia.backend.incidencia.dto.IncidenciaRequestDTO;
import com.incidencia.backend.incidencia.dto.IncidenciaResponseDTO;
import com.incidencia.backend.incidencia.entity.*;
import com.incidencia.backend.incidencia.enums.*;
import com.incidencia.backend.incidencia.repository.*;
import com.incidencia.backend.usuario.entity.Usuario;
import com.incidencia.backend.usuario.repository.UsuarioRepository;
import com.incidencia.backend.asignacion.entity.Asignacion;
import com.incidencia.backend.asignacion.repository.AsignacionRepository;
import com.incidencia.backend.categoria.repository.CategoriaRepository;
import com.incidencia.backend.historialIncidencia.dto.HistorialResponseDTO;
import com.incidencia.backend.historialIncidencia.entity.HistorialIncidencia;
import com.incidencia.backend.historialIncidencia.repository.HistorialIncidenciaRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IncidenciaService {

  /** Tiempo máximo de atención por prioridad, alineado con el bot RPA. */
  private static final Map<PrioridadIncidencia, Long> SLA_HORAS = Map.of(
      PrioridadIncidencia.CRITICA, 8L,
      PrioridadIncidencia.ALTA, 24L,
      PrioridadIncidencia.MEDIA, 48L,
      PrioridadIncidencia.BAJA, 72L);

  private final IncidenciaRepository incidenciaRepository;
  private final AsignacionRepository asignacionRepository;
  private final HistorialIncidenciaRepository historialRepository;
  private final UsuarioRepository usuarioRepository;
  private final CategoriaRepository categoriaRepository;

  @Transactional
  public IncidenciaResponseDTO crearIncidencia(IncidenciaRequestDTO dto) {
    // 1. Obtener el usuario autenticado (el que crea la incidencia)
    String username = SecurityContextHolder.getContext().getAuthentication().getName();
    Usuario usuario = usuarioRepository.findByUsername(username)
        .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado"));

    // 2. Buscar la categoría
    var categoria = categoriaRepository.findById(dto.categoriaId())
        .orElseThrow(() -> new EntityNotFoundException("Categoría no encontrada"));

    // 3. Crear la Incidencia
    Incidencia incidencia = new Incidencia();
    incidencia.setCodigo(generarCodigoUnico());
    incidencia.setTitulo(dto.titulo());
    incidencia.setDescripcion(dto.descripcion());
    incidencia.setUsuario(usuario);
    incidencia.setCategoria(categoria);
    PrioridadIncidencia prioridad = dto.prioridad() != null ? dto.prioridad() : PrioridadIncidencia.MEDIA;
    incidencia.setPrioridad(prioridad);
    incidencia.setFechaLimite(calcularFechaLimite(OffsetDateTime.now(), prioridad));
    incidencia.setEstado(EstadoIncidencia.PENDIENTE);

    incidenciaRepository.save(incidencia);

    // 4. Registrar en el historial (Auditoría)
    registrarHistorial(incidencia, null, EstadoIncidencia.PENDIENTE, usuario, ActorTipo.USUARIO, "Incidencia creada.");

    return mapToDTO(incidencia);
  }

  @Transactional
  public void asignarTecnico(Long incidenciaId, Long tecnicoId) {
    Incidencia incidencia = incidenciaRepository.findById(incidenciaId)
        .orElseThrow(() -> new EntityNotFoundException("Incidencia no encontrada"));

    Usuario tecnico = usuarioRepository.findById(tecnicoId)
        .orElseThrow(() -> new EntityNotFoundException("Técnico no encontrado"));

    // Desactivar asignación anterior si existe
    asignacionRepository.findByIncidenciaIdAndActivoTrue(incidenciaId)
        .ifPresent(asignacionAnterior -> {
          asignacionAnterior.setActivo(false);
          asignacionAnterior.setFechaFin(OffsetDateTime.now());
          asignacionRepository.save(asignacionAnterior);
        });

    // Nueva asignación
    Asignacion nuevaAsignacion = new Asignacion();
    nuevaAsignacion.setIncidencia(incidencia);
    nuevaAsignacion.setTecnico(tecnico);
    nuevaAsignacion.setFechaAsignacion(OffsetDateTime.now());
    nuevaAsignacion.setActivo(true);
    asignacionRepository.save(nuevaAsignacion);

    // Cambiar estado de la incidencia
    EstadoIncidencia estadoAnterior = incidencia.getEstado();
    incidencia.setEstado(EstadoIncidencia.ASIGNADA);
    incidenciaRepository.save(incidencia);

    // Historial
    String usernameAdmin = SecurityContextHolder.getContext().getAuthentication().getName();
    Usuario admin = usuarioRepository.findByUsername(usernameAdmin).orElse(null);
    registrarHistorial(incidencia, estadoAnterior, EstadoIncidencia.ASIGNADA, admin, ActorTipo.USUARIO,
        "Asignada al técnico: " + tecnico.getNombre());
  }

  private void registrarHistorial(Incidencia incidencia, EstadoIncidencia anterior, EstadoIncidencia nuevo,
      Usuario usuario, ActorTipo actor, String comentario) {
    HistorialIncidencia historial = new HistorialIncidencia();
    historial.setIncidencia(incidencia);
    historial.setUsuario(usuario);
    historial.setEstadoAnterior(anterior);
    historial.setEstadoNuevo(nuevo);
    historial.setActorTipo(actor);
    historial.setComentario(comentario);
    historialRepository.save(historial);
  }

  private String generarCodigoUnico() {
    // Genera un código tipo INC-2026-A1B2
    String year = String.valueOf(OffsetDateTime.now().getYear());
    String random = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
    return "INC-" + year + "-" + random;
  }

  private OffsetDateTime calcularFechaLimite(OffsetDateTime base, PrioridadIncidencia prioridad) {
    long horas = SLA_HORAS.getOrDefault(prioridad, 48L);
    return base.plusHours(horas);
  }

  @Transactional(readOnly = true)
  public Page<IncidenciaResponseDTO> listarIncidencias(Pageable pageable) {
    return incidenciaRepository.findAll(pageable).map(this::mapToDTO);
  }

  @Transactional(readOnly = true)
  public IncidenciaResponseDTO obtenerPorId(Long id) {
    Incidencia incidencia = incidenciaRepository.findById(id)
        .orElseThrow(() -> new EntityNotFoundException("Incidencia no encontrada"));
    return mapToDTO(incidencia);
  }

  @Transactional
  public IncidenciaResponseDTO cambiarEstado(Long id, CambioEstadoRequestDTO dto) {
    Incidencia incidencia = incidenciaRepository.findById(id)
        .orElseThrow(() -> new EntityNotFoundException("Incidencia no encontrada"));

    EstadoIncidencia estadoAnterior = incidencia.getEstado();

    // Validación simple: no hacer nada si el estado es el mismo
    if (estadoAnterior == dto.nuevoEstado()) {
      return mapToDTO(incidencia);
    }

    incidencia.setEstado(dto.nuevoEstado());

    // Si se resuelve o cierra, se registra la fecha de resolución
    if (dto.nuevoEstado() == EstadoIncidencia.RESUELTA || dto.nuevoEstado() == EstadoIncidencia.CERRADA) {
      incidencia.setFechaResolucion(OffsetDateTime.now());
    }

    incidenciaRepository.save(incidencia);

    // Obtener usuario actual para el historial
    String username = SecurityContextHolder.getContext().getAuthentication().getName();
    Usuario usuario = usuarioRepository.findByUsername(username).orElse(null);

    registrarHistorial(incidencia, estadoAnterior, dto.nuevoEstado(), usuario, ActorTipo.USUARIO,
        dto.comentario() != null ? dto.comentario() : "Cambio de estado.");

    return mapToDTO(incidencia);
  }

  /**
   * Confirma o ajusta la categoría y prioridad de una incidencia. Se usa
   * después de una sugerencia de IA para que el administrador valide el
   * resultado antes de aplicarlo (RF04 / sección 7.8 del informe).
   */
  @Transactional
  public IncidenciaResponseDTO actualizarClasificacion(Long id, ClasificacionRequestDTO dto) {
    Incidencia incidencia = incidenciaRepository.findById(id)
        .orElseThrow(() -> new EntityNotFoundException("Incidencia no encontrada"));

    var categoria = categoriaRepository.findById(dto.categoriaId())
        .orElseThrow(() -> new EntityNotFoundException("Categoría no encontrada"));

    String clasificacionAnterior = (incidencia.getCategoria() != null
        ? incidencia.getCategoria().getNombre()
        : "Sin categoría") + " / " + incidencia.getPrioridad();

    incidencia.setCategoria(categoria);
    incidencia.setPrioridad(dto.prioridad());
    if (incidencia.getFechaResolucion() == null) {
      OffsetDateTime base = incidencia.getFechaCreacion() != null
          ? incidencia.getFechaCreacion()
          : OffsetDateTime.now();
      incidencia.setFechaLimite(calcularFechaLimite(base, dto.prioridad()));
    }
    incidenciaRepository.save(incidencia);

    String username = SecurityContextHolder.getContext().getAuthentication().getName();
    Usuario usuario = usuarioRepository.findByUsername(username).orElse(null);

    registrarHistorial(incidencia, incidencia.getEstado(), incidencia.getEstado(), usuario, ActorTipo.USUARIO,
        "Clasificación actualizada de [" + clasificacionAnterior + "] a ["
            + categoria.getNombre() + " / " + dto.prioridad() + "]");

    return mapToDTO(incidencia);
  }

  @Transactional(readOnly = true)
  public List<HistorialResponseDTO> obtenerHistorial(Long incidenciaId) {
    if (!incidenciaRepository.existsById(incidenciaId)) {
      throw new EntityNotFoundException("Incidencia no encontrada");
    }

    return historialRepository.findByIncidenciaIdOrderByFechaDesc(incidenciaId)
        .stream()
        .map(h -> new HistorialResponseDTO(
            h.getFecha(),
            h.getEstadoAnterior() != null ? h.getEstadoAnterior().name() : null,
            h.getEstadoNuevo() != null ? h.getEstadoNuevo().name() : null,
            h.getActorTipo().name(),
            h.getUsuario() != null ? h.getUsuario().getNombre() : "Sistema/Bot",
            h.getComentario()))
        .toList();
  }

  // --- MÉTODOS PRIVADOS DE APOYO ---

  private IncidenciaResponseDTO mapToDTO(Incidencia incidencia) {
    // Buscamos al técnico activo en la tabla asignacion
    String tecnicoNombre = asignacionRepository.findByIncidenciaIdAndActivoTrue(incidencia.getId())
        .map(a -> a.getTecnico().getNombre())
        .orElse("Sin asignar");

    return new IncidenciaResponseDTO(
        incidencia.getId(),
        incidencia.getCodigo(),
        incidencia.getTitulo(),
        incidencia.getDescripcion(),
        incidencia.getEstado().name(),
        incidencia.getPrioridad().name(),
        incidencia.getCategoria() != null ? incidencia.getCategoria().getNombre() : "Sin categoría",
        incidencia.getUsuario().getNombre(),
        incidencia.getFechaCreacion(),
        incidencia.getFechaLimite(),
        tecnicoNombre);
  }
}