package com.incidencia.backend.ia.dto;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Respuesta del módulo de IA. Incluye la sugerencia estructurada y metadatos
 * de trazabilidad (modelo, origen, latencia, consumo de tokens).
 */
public record AnalisisIaResponseDTO(
    Long id,
    Long incidenciaId,
    String categoriaSugerida,
    Long categoriaId,
    String prioridadSugerida,
    String resumen,
    String causaProbable,
    String recomendacion,
    List<String> pasosRecomendados,
    Double confianza,
    String modelo,
    String origen,
    Integer tokensEntrada,
    Integer tokensSalida,
    Integer latenciaMs,
    String advertencia,
    OffsetDateTime fechaCreacion) {
}
