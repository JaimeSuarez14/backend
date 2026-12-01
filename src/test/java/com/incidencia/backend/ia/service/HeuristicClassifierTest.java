package com.incidencia.backend.ia.service;

import com.incidencia.backend.categoria.entity.Categoria;
import com.incidencia.backend.incidencia.enums.PrioridadIncidencia;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HeuristicClassifierTest {

  private final HeuristicClassifier classifier = new HeuristicClassifier();

  private final List<Categoria> categorias = List.of(
      categoria(1L, "Red y conectividad", "Problemas de internet, Wi-Fi, VPN y red"),
      categoria(2L, "Hardware", "Equipos, computadoras, periféricos y mantenimiento"),
      categoria(3L, "Software", "Aplicaciones, sistemas y licencias"),
      categoria(4L, "Accesos y cuentas", "Contraseñas, permisos y autenticación"),
      categoria(5L, "Servidores e infraestructura", "Servidores, base de datos y servicios"));

  @Test
  void clasificaUnProblemaDeRedComoPrioridadAlta() {
    var sugerencia = classifier.clasificar(
        "Sin internet en el área de ventas",
        "No tengo internet ni wifi desde ayer y no puedo trabajar",
        categorias);

    assertEquals("Red y conectividad", sugerencia.categoria().getNombre());
    assertEquals(PrioridadIncidencia.ALTA, sugerencia.prioridad());
    assertTrue(sugerencia.confianza() > 0.4);
    assertFalse(sugerencia.pasosRecomendados().isEmpty());
  }

  @Test
  void clasificaUnaFallaDeEquipoComoHardware() {
    var sugerencia = classifier.clasificar(
        "La laptop no enciende",
        "El cargador prende la luz pero la laptop no arranca",
        categorias);

    assertEquals("Hardware", sugerencia.categoria().getNombre());
    assertEquals(PrioridadIncidencia.ALTA, sugerencia.prioridad());
  }

  @Test
  void marcaComoCriticaUnaCaidaDeProduccion() {
    var sugerencia = classifier.clasificar(
        "Servidor de producción caído",
        "El servidor de producción está caído y no responde a nadie",
        categorias);

    assertEquals("Servidores e infraestructura", sugerencia.categoria().getNombre());
    assertEquals(PrioridadIncidencia.CRITICA, sugerencia.prioridad());
  }

  @Test
  void clasificaUnaConsultaComoPrioridadBaja() {
    var sugerencia = classifier.clasificar(
        "Consulta sobre el sistema",
        "Tengo una duda sobre el sistema, no es urgente",
        categorias);

    assertEquals("Software", sugerencia.categoria().getNombre());
    assertEquals(PrioridadIncidencia.BAJA, sugerencia.prioridad());
  }

  @Test
  void fallaSiNoHayCategoriasConfiguradas() {
    assertThrows(IllegalStateException.class,
        () -> classifier.clasificar("Error", "No funciona", List.of()));
  }

  private Categoria categoria(Long id, String nombre, String descripcion) {
    Categoria categoria = new Categoria();
    categoria.setId(id);
    categoria.setNombre(nombre);
    categoria.setDescripcion(descripcion);
    categoria.setActivo(true);
    categoria.setFechaCreacion(OffsetDateTime.now());
    return categoria;
  }
}
