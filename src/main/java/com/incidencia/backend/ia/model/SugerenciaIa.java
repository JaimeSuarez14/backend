package com.incidencia.backend.ia.model;

import com.incidencia.backend.categoria.entity.Categoria;
import com.incidencia.backend.incidencia.enums.PrioridadIncidencia;

import java.util.List;

/**
 * Resultado normalizado de un análisis, independientemente de si provino
 * de OpenAI o del clasificador local.
 */
public record SugerenciaIa(
    Categoria categoria,
    PrioridadIncidencia prioridad,
    String resumen,
    String causaProbable,
    String recomendacion,
    List<String> pasosRecomendados,
    double confianza) {
}
