package com.incidencia.backend.dashboard.dto;

import java.util.List;

/**
 * Indicadores consolidados para el tablero de control. Incluye volumetría por
 * estado, prioridad y categoría, cumplimiento de SLA, uso de IA y alertas del
 * bot RPA.
 */
public record DashboardResumenDTO(
    long totalIncidencias,
    long abiertas,
    long resueltas,
    long vencidas,
    long sinAsignar,
    double tiempoMedioResolucionHoras,
    double tasaResolucion,
    long analisisIa,
    long analisisOpenAi,
    long analisisHeuristicos,
    long notificaciones,
    long notificacionesNoLeidas,
    List<ConteoDTO> porEstado,
    List<ConteoDTO> porPrioridad,
    List<ConteoDTO> porCategoria,
    List<IncidenciaVencidaDTO> vencidasRecientes) {
}
