package com.incidencia.backend.historialIncidencia.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

import com.incidencia.backend.incidencia.entity.Incidencia;
import com.incidencia.backend.incidencia.enums.ActorTipo;
import com.incidencia.backend.incidencia.enums.EstadoIncidencia;
import com.incidencia.backend.usuario.entity.Usuario;

@Entity
@Table(name = "historial_incidencia")
@Getter
@Setter
@NoArgsConstructor
public class HistorialIncidencia {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "incidencia_id", nullable = false)
  private Incidencia incidencia;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "usuario_id") // Puede ser nulo si el actor es el BOT o SISTEMA
  private Usuario usuario;

  @Enumerated(EnumType.STRING)
  @Column(name = "estado_anterior", length = 20)
  private EstadoIncidencia estadoAnterior;

  @Enumerated(EnumType.STRING)
  @Column(name = "estado_nuevo", length = 20)
  private EstadoIncidencia estadoNuevo;

  @Enumerated(EnumType.STRING)
  @Column(name = "actor_tipo", nullable = false, length = 20)
  private ActorTipo actorTipo = ActorTipo.USUARIO;

  @Column(columnDefinition = "text")
  private String comentario;

  @Column(nullable = false, updatable = false)
  private OffsetDateTime fecha;

  @PrePersist
  protected void onCreate() {
    this.fecha = OffsetDateTime.now();
  }
}