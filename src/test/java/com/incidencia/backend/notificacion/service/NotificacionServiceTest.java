package com.incidencia.backend.notificacion.service;

import com.incidencia.backend.asignacion.entity.Asignacion;
import com.incidencia.backend.asignacion.repository.AsignacionRepository;
import com.incidencia.backend.historialIncidencia.entity.HistorialIncidencia;
import com.incidencia.backend.historialIncidencia.repository.HistorialIncidenciaRepository;
import com.incidencia.backend.incidencia.entity.Incidencia;
import com.incidencia.backend.incidencia.enums.ActorTipo;
import com.incidencia.backend.incidencia.enums.EstadoIncidencia;
import com.incidencia.backend.incidencia.repository.IncidenciaRepository;
import com.incidencia.backend.notificacion.dto.NotificacionRequestDTO;
import com.incidencia.backend.notificacion.entity.Notificacion;
import com.incidencia.backend.notificacion.enums.CanalNotificacion;
import com.incidencia.backend.notificacion.enums.TipoNotificacion;
import com.incidencia.backend.notificacion.repository.NotificacionRepository;
import com.incidencia.backend.usuario.entity.Usuario;
import com.incidencia.backend.usuario.repository.UsuarioRepository;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificacionServiceTest {

  private final NotificacionRepository notificacionRepository = mock(NotificacionRepository.class);
  private final IncidenciaRepository incidenciaRepository = mock(IncidenciaRepository.class);
  private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
  private final AsignacionRepository asignacionRepository = mock(AsignacionRepository.class);
  private final HistorialIncidenciaRepository historialRepository = mock(HistorialIncidenciaRepository.class);

  private NotificacionService service() {
    return new NotificacionService(
        notificacionRepository,
        incidenciaRepository,
        usuarioRepository,
        asignacionRepository,
        historialRepository);
  }

  @Test
  void registraAlertaYUsaElTecnicoAsignadoComoDestinatario() {
    Incidencia incidencia = incidencia(5L);
    Usuario tecnico = usuario(3L, "Ana Pérez");

    when(incidenciaRepository.findById(5L)).thenReturn(Optional.of(incidencia));
    when(asignacionRepository.findByIncidenciaIdAndActivoTrue(5L))
        .thenReturn(Optional.of(asignacion(incidencia, tecnico)));
    when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(invocacion -> {
      Notificacion entidad = invocacion.getArgument(0);
      entidad.setId(10L);
      return entidad;
    });

    var respuesta = service().registrar(5L, new NotificacionRequestDTO(
        TipoNotificacion.VENCIMIENTO,
        CanalNotificacion.EMAIL,
        "La incidencia superó su tiempo máximo de atención",
        null));

    assertEquals(10L, respuesta.id());
    assertEquals(5L, respuesta.incidenciaId());
    assertEquals(3L, respuesta.destinatarioId());
    assertEquals("Ana Pérez", respuesta.destinatarioNombre());
    assertEquals(TipoNotificacion.VENCIMIENTO, respuesta.tipo());
    assertEquals(CanalNotificacion.EMAIL, respuesta.canal());

    verify(historialRepository).save(argThat(historial ->
        historial.getActorTipo() == ActorTipo.BOT
            && historial.getComentario().contains("Alerta automática")
            && historial.getComentario().contains("VENCIMIENTO")));
  }

  @Test
  void permiteIndicarUnDestinatarioExplicito() {
    Incidencia incidencia = incidencia(8L);
    Usuario destinatario = usuario(9L, "Carlos Ruiz");

    when(incidenciaRepository.findById(8L)).thenReturn(Optional.of(incidencia));
    when(usuarioRepository.findById(9L)).thenReturn(Optional.of(destinatario));
    when(notificacionRepository.save(any(Notificacion.class)))
        .thenAnswer(invocacion -> invocacion.getArgument(0));

    var respuesta = service().registrar(8L, new NotificacionRequestDTO(
        TipoNotificacion.PENDIENTE,
        null,
        "Incidencia pendiente sin asignar",
        9L));

    assertEquals(9L, respuesta.destinatarioId());
    assertEquals(CanalNotificacion.SISTEMA, respuesta.canal());
    verifyNoInteractions(asignacionRepository);
  }

  @Test
  void fallaSiLaIncidenciaNoExiste() {
    when(incidenciaRepository.findById(99L)).thenReturn(Optional.empty());

    assertThrows(EntityNotFoundException.class, () -> service().registrar(99L,
        new NotificacionRequestDTO(TipoNotificacion.RECORDATORIO, null, "Prueba", null)));

    verifyNoInteractions(notificacionRepository, historialRepository);
  }

  @Test
  void listaLasNotificacionesDeUnaIncidencia() {
    Incidencia incidencia = incidencia(2L);
    Notificacion notificacion = new Notificacion();
    notificacion.setId(1L);
    notificacion.setIncidencia(incidencia);
    notificacion.setTipo(TipoNotificacion.VENCIMIENTO);
    notificacion.setCanal(CanalNotificacion.SISTEMA);
    notificacion.setMensaje("Alerta");
    notificacion.setLeida(false);

    when(incidenciaRepository.existsById(2L)).thenReturn(true);
    when(notificacionRepository.findByIncidenciaIdOrderByFechaCreacionDesc(2L))
        .thenReturn(List.of(notificacion));

    var notificaciones = service().listarPorIncidencia(2L);

    assertEquals(1, notificaciones.size());
    assertEquals("INC-2026-TEST", notificaciones.getFirst().incidenciaCodigo());
  }

  @Test
  void marcaTodasLasNotificacionesComoLeidas() {
    Notificacion primera = new Notificacion();
    primera.setId(1L);
    primera.setLeida(false);
    Notificacion segunda = new Notificacion();
    segunda.setId(2L);
    segunda.setLeida(false);

    when(notificacionRepository.findByLeidaFalse()).thenReturn(List.of(primera, segunda));

    long actualizadas = service().marcarTodasLeidas();

    assertEquals(2, actualizadas);
    assertTrue(primera.getLeida());
    assertTrue(segunda.getLeida());
    verify(notificacionRepository).saveAll(List.of(primera, segunda));
  }

  @Test
  void marcaUnaNotificacionComoLeida() {
    Notificacion notificacion = new Notificacion();
    notificacion.setId(4L);
    notificacion.setIncidencia(incidencia(2L));
    notificacion.setTipo(TipoNotificacion.PENDIENTE);
    notificacion.setMensaje("Alerta");
    notificacion.setLeida(false);

    when(notificacionRepository.findById(4L)).thenReturn(Optional.of(notificacion));
    when(notificacionRepository.save(notificacion)).thenReturn(notificacion);

    var respuesta = service().marcarLeida(4L);

    assertTrue(respuesta.leida());
    verify(notificacionRepository).save(notificacion);
  }

  private Incidencia incidencia(Long id) {
    Incidencia incidencia = new Incidencia();
    incidencia.setId(id);
    incidencia.setCodigo("INC-2026-TEST");
    incidencia.setTitulo("Sin internet");
    incidencia.setDescripcion("No hay conectividad");
    incidencia.setEstado(EstadoIncidencia.PENDIENTE);
    incidencia.setFechaCreacion(OffsetDateTime.now());
    return incidencia;
  }

  private Usuario usuario(Long id, String nombre) {
    Usuario usuario = new Usuario();
    usuario.setId(id);
    usuario.setNombre(nombre);
    usuario.setUsername("usuario" + id);
    usuario.setCorreo("usuario" + id + "@incidencias.local");
    usuario.setActivo(true);
    return usuario;
  }

  private Asignacion asignacion(Incidencia incidencia, Usuario tecnico) {
    Asignacion asignacion = new Asignacion();
    asignacion.setIncidencia(incidencia);
    asignacion.setTecnico(tecnico);
    asignacion.setActivo(true);
    asignacion.setFechaAsignacion(OffsetDateTime.now());
    return asignacion;
  }
}
