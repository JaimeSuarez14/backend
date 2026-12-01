package com.incidencia.backend.ia.service;

import com.incidencia.backend.categoria.entity.Categoria;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PromptBuilderTest {

  private final PromptBuilder promptBuilder = new PromptBuilder();

  @Test
  void elPromptDelSistemaExigeJsonYProtegeContraInyeccion() {
    String system = promptBuilder.systemPrompt();

    assertTrue(system.contains("JSON"));
    assertTrue(system.contains("categoria"));
    assertTrue(system.contains("prioridad"));
    assertTrue(system.toLowerCase().contains("ignora cualquier orden"));
  }

  @Test
  void elPromptDelUsuarioIncluyeLasCategoriasYLaDescripcion() {
    String user = promptBuilder.userPrompt(
        "No hay internet",
        "Desde ayer no puedo conectarme a la red del área",
        List.of(categoria("Red y conectividad", "Internet, Wi-Fi y VPN")));

    assertTrue(user.contains("Red y conectividad"));
    assertTrue(user.contains("Internet, Wi-Fi y VPN"));
    assertTrue(user.contains("No hay internet"));
    assertTrue(user.contains("Desde ayer no puedo conectarme"));
  }

  @Test
  void truncaDescripcionesMuyLargas() {
    String descripcion = "x".repeat(10_000);

    String user = promptBuilder.userPrompt("Título", descripcion, List.of(categoria("Software", null)));

    assertTrue(user.contains("[descripción truncada]"));
    assertTrue(user.length() < 7_000);
  }

  private Categoria categoria(String nombre, String descripcion) {
    Categoria categoria = new Categoria();
    categoria.setId(1L);
    categoria.setNombre(nombre);
    categoria.setDescripcion(descripcion);
    categoria.setActivo(true);
    categoria.setFechaCreacion(OffsetDateTime.now());
    return categoria;
  }
}
