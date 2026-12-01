package com.incidencia.backend.notificacion.service;

import com.incidencia.backend.asignacion.repository.AsignacionRepository;
import com.incidencia.backend.historialIncidencia.entity.HistorialIncidencia;
import com.incidencia.backend.historialIncidencia.repository.HistorialIncidenciaRepository;
import com.incidencia.backend.incidencia.entity.Incidencia;
import com.incidencia.backend.incidencia.enums.ActorTipo;
import com.incidencia.backend.incidencia.repository.IncidenciaRepository;
import com.incidencia.backend.notificacion.dto.NotificacionRequestDTO;
import com.incidencia.backend.notificacion.dto.NotificacionResponseDTO;
import com.incidencia.backend.notificacion.entity.Notificacion;
import com.incidencia.backend.notificacion.enums.CanalNotificacion;
import com.incidencia.backend.notificacion.repository.NotificacionRepository;
import com.incidencia.backend.usuario.entity.Usuario;
import com.incidencia.backend.usuario.repository.UsuarioRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Registra las alertas del bot RPA y deja constancia en el historial de la
 * incidencia con {@link ActorTipo#BOT}. El bot nunca cambia el estado de la
 * incidencia: solo notifica para que el personal actúe.
 */
@Service
@RequiredArgsConstructor
public class NotificacionService {

  private final NotificacionRepository notificacionRepository;
  private final IncidenciaRepository incidenciaRepository;
  private final UsuarioRepository usuarioRepository;
  private final AsignacionRepository asignacionRepository;
  private final HistorialIncidenciaRepository historialRepository;

  @Transactional
  public NotificacionResponseDTO registrar(Long incidenciaId, NotificacionRequestDTO dto) {
    Incidencia incidencia = incidenciaRepository.findById(incidenciaId)
        .orElseThrow(() -> new EntityNotFoundException("Incidencia no encontrada"));

    Usuario destinatario = resolverDestinatario(incidenciaId, dto.destinatarioId());

    Notificacion notificacion = new Notificacion();
    notificacion.setIncidencia(incidencia);
    notificacion.setDestinatario(destinatario);
    notificacion.setTipo(dto.tipo());
    notificacion.setCanal(dto.canal() != null ? dto.canal() : CanalNotificacion.SISTEMA);
    notificacion.setMensaje(dto.mensaje().trim());
    notificacion.setLeida(false);

    Notificacion guardada = notificacionRepository.save(notificacion);
    registrarHistorialBot(incidencia, guardada);

    return mapToDTO(guardada);
  }

  @Transactional(readOnly = true)
  public List<NotificacionResponseDTO> listarPorIncidencia(Long incidenciaId) {
    if (!incidenciaRepository.existsById(incidenciaId)) {
      throw new EntityNotFoundException("Incidencia no encontrada");
    }
    return notificacionRepository.findByIncidenciaIdOrderByFechaCreacionDesc(incidenciaId)
        .stream()
        .map(this::mapToDTO)
        .toList();
  }

  @Transactional(readOnly = true)
  public Page<NotificacionResponseDTO> listarRecientes(Pageable pageable) {
    return notificacionRepository.findAllByOrderByFechaCreacionDesc(pageable)
        .map(this::mapToDTO);
  }

  @Transactional(readOnly = true)
  public long contarNoLeidas() {
    return notificacionRepository.countByLeidaFalse();
  }

  @Transactional
  public NotificacionResponseDTO marcarLeida(Long id) {
    Notificacion notificacion = notificacionRepository.findById(id)
        .orElseThrow(() -> new EntityNotFoundException("Notificación no encontrada"));
    notificacion.setLeida(true);
    return mapToDTO(notificacionRepository.save(notificacion));
  }

  @Transactional
  public long marcarTodasLeidas() {
    List<Notificacion> pendientes = notificacionRepository.findByLeidaFalse();
    pendientes.forEach(notificacion -> notificacion.setLeida(true));
    notificacionRepository.saveAll(pendientes);
    return pendientes.size();
  }

  private Usuario resolverDestinatario(Long incidenciaId, Long destinatarioId) {
    if (destinatarioId != null) {
      return usuarioRepository.findById(destinatarioId)
          .orElseThrow(() -> new EntityNotFoundException("Destinatario no encontrado"));
    }
    return asignacionRepository.findByIncidenciaIdAndActivoTrue(incidenciaId)
        .map(asignacion -> asignacion.getTecnico())
        .orElse(null);
  }

  private void registrarHistorialBot(Incidencia incidencia, Notificacion notificacion) {
    HistorialIncidencia historial = new HistorialIncidencia();
    historial.setIncidencia(incidencia);
    historial.setUsuario(null);
    historial.setEstadoAnterior(null);
    historial.setEstadoNuevo(null);
    historial.setActorTipo(ActorTipo.BOT);
    historial.setComentario("Alerta automática [" + notificacion.getTipo() + "]: "
        + notificacion.getMensaje());
    historialRepository.save(historial);
  }

  private NotificacionResponseDTO mapToDTO(Notificacion notificacion) {
    return new NotificacionResponseDTO(
        notificacion.getId(),
        notificacion.getIncidencia().getId(),
        notificacion.getIncidencia().getCodigo(),
        notificacion.getDestinatario() != null ? notificacion.getDestinatario().getId() : null,
        notificacion.getDestinatario() != null ? notificacion.getDestinatario().getNombre() : null,
        notificacion.getTipo(),
        notificacion.getCanal(),
        notificacion.getMensaje(),
        notificacion.getLeida(),
        notificacion.getFechaCreacion());
  }
}
