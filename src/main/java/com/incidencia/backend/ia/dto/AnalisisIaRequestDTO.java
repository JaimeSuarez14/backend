package com.incidencia.backend.ia.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Petición de análisis previo (no persiste el resultado).
 * Se usa desde el formulario de creación para autocompletar categoría y prioridad.
 */
public record AnalisisIaRequestDTO(
    @NotBlank(message = "El título es obligatorio")
    @Size(max = 150, message = "El título no debe superar los 150 caracteres")
    String titulo,

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 6000, message = "La descripción no debe superar los 6000 caracteres")
    String descripcion,

    Long categoriaId) {
}
