package com.incidencia.backend.ia.entity;

import com.incidencia.backend.categoria.entity.Categoria;
import com.incidencia.backend.ia.enums.OrigenAnalisis;
import com.incidencia.backend.incidencia.entity.Incidencia;
import com.incidencia.backend.incidencia.enums.PrioridadIncidencia;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * Historial de análisis generados por IA. Cada análisis queda registrado con
 * su modelo, origen y nivel de confianza para mantener trazabilidad.
 */
@Entity
@Table(name = "analisis_ia")
@Getter
@Setter
@NoArgsConstructor
public class AnalisisIa {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Nulo cuando el análisis es una previsualización desde el formulario. */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "incidencia_id")
  private Incidencia incidencia;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "categoria_sugerida_id")
  private Categoria categoriaSugerida;

  @Column(name = "categoria_sugerida", nullable = false, length = 120)
  private String categoriaSugeridaNombre;

  @Enumerated(EnumType.STRING)
  @Column(name = "prioridad_sugerida", nullable = false, length = 20)
  private PrioridadIncidencia prioridadSugerida;

  @Column(name = "resumen", nullable = false, columnDefinition = "text")
  private String resumen;

  @Column(name = "causa_probable", columnDefinition = "text")
  private String causaProbable;

  @Column(name = "recomendacion", nullable = false, columnDefinition = "text")
  private String recomendacion;

  /** Arreglo JSON con los pasos recomendados. */
  @Column(name = "pasos_recomendados", columnDefinition = "text")
  private String pasosRecomendados;

  @Column(name = "confianza")
  private Double confianza;

  @Column(name = "modelo", nullable = false, length = 80)
  private String modelo;

  @Enumerated(EnumType.STRING)
  @Column(name = "origen", nullable = false, length = 20)
  private OrigenAnalisis origen;

  @Column(name = "tokens_entrada")
  private Integer tokensEntrada;

  @Column(name = "tokens_salida")
  private Integer tokensSalida;

  @Column(name = "latencia_ms")
  private Integer latenciaMs;

  @Column(name = "advertencia", columnDefinition = "text")
  private String advertencia;

  @Column(name = "fecha_creacion", nullable = false, updatable = false)
  private OffsetDateTime fechaCreacion;

  @PrePersist
  void onCreate() {
    if (fechaCreacion == null) {
      fechaCreacion = OffsetDateTime.now();
    }
  }
}
