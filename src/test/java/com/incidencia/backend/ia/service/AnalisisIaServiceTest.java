package com.incidencia.backend.ia.service;

import com.incidencia.backend.categoria.entity.Categoria;
import com.incidencia.backend.categoria.repository.CategoriaRepository;
import com.incidencia.backend.historialIncidencia.entity.HistorialIncidencia;
import com.incidencia.backend.historialIncidencia.repository.HistorialIncidenciaRepository;
import com.incidencia.backend.ia.config.OpenAiProperties;
import com.incidencia.backend.ia.dto.AnalisisIaRequestDTO;
import com.incidencia.backend.ia.entity.AnalisisIa;
import com.incidencia.backend.ia.repository.AnalisisIaRepository;
import com.incidencia.backend.incidencia.entity.Incidencia;
import com.incidencia.backend.incidencia.enums.ActorTipo;
import com.incidencia.backend.incidencia.repository.IncidenciaRepository;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AnalisisIaServiceTest {

  private final AnalisisIaRepository analisisRepository = mock(AnalisisIaRepository.class);
  private final CategoriaRepository categoriaRepository = mock(CategoriaRepository.class);
  private final IncidenciaRepository incidenciaRepository = mock(IncidenciaRepository.class);
  private final HistorialIncidenciaRepository historialRepository = mock(HistorialIncidenciaRepository.class);
  private final OpenAiClient openAiClient = mock(OpenAiClient.class);
  private final OpenAiProperties properties = new OpenAiProperties();

  private AnalisisIaService service() {
    return new AnalisisIaService(
        analisisRepository,
        categoriaRepository,
        incidenciaRepository,
        historialRepository,
        openAiClient,
        new PromptBuilder(),
        new HeuristicClassifier(),
        properties,
        new ObjectMapper());
  }

  @Test
  void usaElClasificadorLocalCuandoNoHayApiKey() {
    properties.setApiKey("");
    properties.setFallbackEnabled(true);
    when(categoriaRepository.findByActivoTrueOrderByNombreAsc())
        .thenReturn(List.of(categoria(1L, "Red y conectividad")));

    var respuesta = service().analizar(new AnalisisIaRequestDTO(
        "Sin internet", "No tengo internet ni wifi desde ayer", null));

    assertEquals("Red y conectividad", respuesta.categoriaSugerida());
    assertEquals("HEURISTICO", respuesta.origen());
    assertNotNull(respuesta.advertencia());
    verifyNoInteractions(openAiClient);
  }

  @Test
  void aplicaRespaldoLocalSiOpenAiFalla() {
    properties.setApiKey("sk-prueba");
    properties.setFallbackEnabled(true);
    when(categoriaRepository.findByActivoTrueOrderByNombreAsc())
        .thenReturn(List.of(categoria(1L, "Red y conectividad")));
    when(openAiClient.completar(any(), any()))
        .thenThrow(new IaNoDisponibleException("OpenAI respondió con estado 401"));

    var respuesta = service().analizar(new AnalisisIaRequestDTO(
        "Sin internet", "No tengo internet ni wifi desde ayer", null));

    assertEquals("HEURISTICO", respuesta.origen());
    assertTrue(respuesta.advertencia().contains("401"));
  }

  @Test
  void propagaElErrorSiElRespaldoEstaDeshabilitado() {
    properties.setApiKey("sk-prueba");
    properties.setFallbackEnabled(false);
    when(categoriaRepository.findByActivoTrueOrderByNombreAsc())
        .thenReturn(List.of(categoria(1L, "Red y conectividad")));
    when(openAiClient.completar(any(), any()))
        .thenThrow(new IaNoDisponibleException("OpenAI respondió con estado 429"));

    assertThrows(IaNoDisponibleException.class, () -> service().analizar(
        new AnalisisIaRequestDTO("Sin internet", "No tengo internet", null)));
  }

  @Test
  void guardaElAnalisisYRegistraElEventoEnElHistorial() {
    properties.setApiKey("");
    properties.setFallbackEnabled(true);
    when(categoriaRepository.findByActivoTrueOrderByNombreAsc())
        .thenReturn(List.of(categoria(2L, "Hardware")));
    when(incidenciaRepository.findById(7L)).thenReturn(Optional.of(incidencia(7L)));
    when(analisisRepository.save(any(AnalisisIa.class))).thenAnswer(invocacion -> {
      AnalisisIa entidad = invocacion.getArgument(0);
      entidad.setId(99L);
      return entidad;
    });

    var respuesta = service().analizarIncidencia(7L);

    assertEquals(99L, respuesta.id());
    assertEquals(7L, respuesta.incidenciaId());
    assertEquals("Hardware", respuesta.categoriaSugerida());
    verify(historialRepository).save(argThat(historial ->
        historial.getActorTipo() == ActorTipo.SISTEMA
            && historial.getComentario().contains("Análisis IA")));
  }

  private Categoria categoria(Long id, String nombre) {
    Categoria categoria = new Categoria();
    categoria.setId(id);
    categoria.setNombre(nombre);
    categoria.setActivo(true);
    categoria.setFechaCreacion(OffsetDateTime.now());
    return categoria;
  }

  private Incidencia incidencia(Long id) {
    Incidencia incidencia = new Incidencia();
    incidencia.setId(id);
    incidencia.setTitulo("La laptop no enciende");
    incidencia.setDescripcion("El cargador prende la luz pero la laptop no arranca");
    return incidencia;
  }
}
