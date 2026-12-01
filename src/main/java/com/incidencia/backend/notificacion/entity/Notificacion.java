package com.incidencia.backend.notificacion.entity;

import com.incidencia.backend.incidencia.entity.Incidencia;
import com.incidencia.backend.notificacion.enums.CanalNotificacion;
import com.incidencia.backend.notificacion.enums.TipoNotificacion;
import com.incidencia.backend.usuario.entity.Usuario;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * Alerta o comunicación generada por el bot de automatización. Se conserva
 * como evidencia de las notificaciones enviadas al personal responsable.
 */
@Entity
@Table(name = "notificacion")
@Getter
@Setter
@NoArgsConstructor
public class Notificacion {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "incidencia_id", nullable = false)
  private Incidencia incidencia;

  /** Técnico responsable. Puede ser nulo si la incidencia aún no está asignada. */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "destinatario_id")
  private Usuario destinatario;

  @Enumerated(EnumType.STRING)
  @Column(name = "tipo", nullable = false, length = 30)
  private TipoNotificacion tipo;

  @Enumerated(EnumType.STRING)
  @Column(name = "canal", nullable = false, length = 20)
  private CanalNotificacion canal = CanalNotificacion.SISTEMA;

  @Column(name = "mensaje", nullable = false, columnDefinition = "text")
  private String mensaje;

  @Column(name = "leida", nullable = false)
  private Boolean leida = false;

  @Column(name = "fecha_creacion", nullable = false, updatable = false)
  private OffsetDateTime fechaCreacion;

  @PrePersist
  void onCreate() {
    if (fechaCreacion == null) {
      fechaCreacion = OffsetDateTime.now();
    }
    if (leida == null) {
      leida = false;
    }
    if (canal == null) {
      canal = CanalNotificacion.SISTEMA;
    }
  }
}
