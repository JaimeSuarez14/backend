package com.incidencia.backend.incidencia.entity;

import com.incidencia.backend.asignacion.entity.Asignacion;
import com.incidencia.backend.categoria.entity.Categoria;
import com.incidencia.backend.incidencia.enums.EstadoIncidencia;
import com.incidencia.backend.incidencia.enums.PrioridadIncidencia;
import com.incidencia.backend.usuario.entity.Usuario; // Ajusta el import según tu paquete real de Usuario

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "incidencia")
@Getter
@Setter
@NoArgsConstructor
public class Incidencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo", nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(name = "titulo", nullable = false, length = 150)
    private String titulo;

    @Column(name = "descripcion", nullable = false, columnDefinition = "text")
    private String descripcion;

    // Creador de la incidencia
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @Enumerated(EnumType.STRING)
    @Column(name = "prioridad", nullable = false, length = 20)
    private PrioridadIncidencia prioridad = PrioridadIncidencia.MEDIA;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoIncidencia estado = EstadoIncidencia.PENDIENTE;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private OffsetDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion")
    private OffsetDateTime fechaActualizacion;

    @Column(name = "fecha_limite")
    private OffsetDateTime fechaLimite;

    @Column(name = "fecha_resolucion")
    private OffsetDateTime fechaResolucion;

    // Historial de asignaciones (NO un único técnico)
    @OneToMany(mappedBy = "incidencia", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Asignacion> asignaciones = new ArrayList<>();

    @PrePersist
    void onCreate() {
        if (fechaCreacion == null)
            fechaCreacion = OffsetDateTime.now();
    }

    // Helper opcional para obtener el técnico activo (sin mapear columna)
    @Transient
    public Usuario getTecnicoAsignadoActual() {
        return asignaciones.stream()
                .filter(Asignacion::getActivo)
                .map(Asignacion::getTecnico)
                .findFirst()
                .orElse(null);
    }
}