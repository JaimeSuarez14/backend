package com.incidencia.backend.ia.service;

import com.incidencia.backend.categoria.entity.Categoria;
import com.incidencia.backend.categoria.repository.CategoriaRepository;
import com.incidencia.backend.historialIncidencia.entity.HistorialIncidencia;
import com.incidencia.backend.historialIncidencia.repository.HistorialIncidenciaRepository;
import com.incidencia.backend.ia.config.OpenAiProperties;
import com.incidencia.backend.ia.dto.AnalisisIaRequestDTO;
import com.incidencia.backend.ia.dto.AnalisisIaResponseDTO;
import com.incidencia.backend.ia.entity.AnalisisIa;
import com.incidencia.backend.ia.enums.OrigenAnalisis;
import com.incidencia.backend.ia.model.SugerenciaIa;
import com.incidencia.backend.ia.repository.AnalisisIaRepository;
import com.incidencia.backend.incidencia.entity.Incidencia;
import com.incidencia.backend.incidencia.enums.ActorTipo;
import com.incidencia.backend.incidencia.enums.PrioridadIncidencia;
import com.incidencia.backend.incidencia.repository.IncidenciaRepository;
import com.incidencia.backend.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AnalisisIaService {

  private static final Logger log = LoggerFactory.getLogger(AnalisisIaService.class);

  private final AnalisisIaRepository analisisIaRepository;
  private final CategoriaRepository categoriaRepository;
  private final IncidenciaRepository incidenciaRepository;
  private final HistorialIncidenciaRepository historialRepository;
  private final OpenAiClient openAiClient;
  private final PromptBuilder promptBuilder;
  private final HeuristicClassifier heuristicClassifier;
  private final OpenAiProperties properties;
  private final ObjectMapper objectMapper;

  private record Resultado(
      SugerenciaIa sugerencia,
      String modelo,
      OrigenAnalisis origen,
      Integer tokensEntrada,
      Integer tokensSalida,
      int latenciaMs,
      String advertencia) {
  }

  /**
   * Analiza una descripción sin persistir el resultado. Se usa para la
   * previsualización del formulario de creación.
   */
  public AnalisisIaResponseDTO analizar(AnalisisIaRequestDTO dto) {
    List<Categoria> categorias = categoriaRepository.findByActivoTrueOrderByNombreAsc();
    Resultado resultado = generar(dto.titulo(), dto.descripcion(), categorias);
    return construirRespuesta(null, resultado);
  }

  /**
   * Analiza una incidencia existente y guarda el resultado para trazabilidad.
   */
  @Transactional
  public AnalisisIaResponseDTO analizarIncidencia(Long incidenciaId) {
    Incidencia incidencia = incidenciaRepository.findById(incidenciaId)
        .orElseThrow(() -> new ResourceNotFoundException(
            "Incidencia no encontrada con ID: " + incidenciaId));

    List<Categoria> categorias = categoriaRepository.findByActivoTrueOrderByNombreAsc();
    Resultado resultado = generar(incidencia.getTitulo(), incidencia.getDescripcion(), categorias);

    AnalisisIa entidad = new AnalisisIa();
    entidad.setIncidencia(incidencia);
    entidad.setCategoriaSugerida(resultado.sugerencia().categoria());
    entidad.setCategoriaSugeridaNombre(resultado.sugerencia().categoria().getNombre());
    entidad.setPrioridadSugerida(resultado.sugerencia().prioridad());
    entidad.setResumen(resultado.sugerencia().resumen());
    entidad.setCausaProbable(resultado.sugerencia().causaProbable());
    entidad.setRecomendacion(resultado.sugerencia().recomendacion());
    entidad.setPasosRecomendados(serializarPasos(resultado.sugerencia().pasosRecomendados()));
    entidad.setConfianza(resultado.sugerencia().confianza());
    entidad.setModelo(resultado.modelo());
    entidad.setOrigen(resultado.origen());
    entidad.setTokensEntrada(resultado.tokensEntrada());
    entidad.setTokensSalida(resultado.tokensSalida());
    entidad.setLatenciaMs(resultado.latenciaMs());
    entidad.setAdvertencia(resultado.advertencia());

    AnalisisIa guardado = analisisIaRepository.save(entidad);
    registrarHistorial(incidencia, resultado);

    return construirRespuesta(guardado, resultado);
  }

  @Transactional(readOnly = true)
  public Optional<AnalisisIaResponseDTO> ultimoAnalisis(Long incidenciaId) {
    if (!incidenciaRepository.existsById(incidenciaId)) {
      throw new ResourceNotFoundException("Incidencia no encontrada con ID: " + incidenciaId);
    }
    return analisisIaRepository.findFirstByIncidencia_IdOrderByFechaCreacionDesc(incidenciaId)
        .map(this::construirRespuestaDesdeEntidad);
  }

  // -------------------------------------------------------------------------
  // Generación y validación
  // -------------------------------------------------------------------------

  private Resultado generar(String titulo, String descripcion, List<Categoria> categorias) {
    if (categorias.isEmpty()) {
      throw new IllegalStateException(
          "No hay categorías activas configuradas. Crea al menos una categoría antes de usar la IA.");
    }

    if (!properties.isConfigurada()) {
      if (!properties.isFallbackEnabled()) {
        throw new IaNoDisponibleException(
            "La integración con OpenAI no está configurada (falta OPENAI_API_KEY).");
      }
      SugerenciaIa sugerencia = heuristicClassifier.clasificar(titulo, descripcion, categorias);
      return new Resultado(sugerencia, "reglas-locales", OrigenAnalisis.HEURISTICO,
          null, null, 0,
          "OPENAI_API_KEY no está configurada; se usó el clasificador local de respaldo.");
    }

    try {
      OpenAiClient.OpenAiCompletion completion = openAiClient.completar(
          promptBuilder.systemPrompt(),
          promptBuilder.userPrompt(titulo, descripcion, categorias));

      SugerenciaIa sugerencia = interpretarRespuesta(
          completion.contenido(), titulo, descripcion, categorias);

      return new Resultado(sugerencia, properties.getModel(), OrigenAnalisis.OPENAI,
          completion.tokensEntrada(), completion.tokensSalida(), completion.latenciaMs(), null);
    } catch (RuntimeException ex) {
      if (!properties.isFallbackEnabled()) {
        if (ex instanceof IaNoDisponibleException noDisponible) {
          throw noDisponible;
        }
        throw new IaNoDisponibleException("No se pudo completar el análisis con OpenAI", ex);
      }

      log.warn("Análisis con OpenAI falló; se aplica el clasificador local: {}", ex.getMessage());
      SugerenciaIa sugerencia = heuristicClassifier.clasificar(titulo, descripcion, categorias);
      String motivo = ex instanceof IaNoDisponibleException
          ? ex.getMessage()
          : "error de comunicación con el servicio";
      return new Resultado(sugerencia, "reglas-locales", OrigenAnalisis.HEURISTICO,
          null, null, 0,
          "OpenAI no estuvo disponible (" + motivo + "). Se aplicó el clasificador local.");
    }
  }

  private SugerenciaIa interpretarRespuesta(
      String contenido, String titulo, String descripcion, List<Categoria> categorias) {

    JsonNode json = parsearJson(contenido);

    Categoria categoria = resolverCategoria(json.path("categoria").asString(""), categorias);
    PrioridadIncidencia prioridad = parsearPrioridad(json.path("prioridad").asString(""));

    String resumen = limitar(json.path("resumen").asString(""), 500);
    String causa = limitar(json.path("causaProbable").asString(""), 800);
    String recomendacion = limitar(json.path("recomendacion").asString(""), 1500);
    List<String> pasos = leerPasos(json.path("pasos"));
    double confianza = limitarConfianza(json.path("confianza").asDouble(0.5));

    SugerenciaIa respaldo = null;
    if (categoria == null || resumen.isBlank() || recomendacion.isBlank() || pasos.isEmpty()) {
      respaldo = heuristicClassifier.clasificar(titulo, descripcion, categorias);
    }

    if (categoria == null) {
      categoria = respaldo.categoria();
    }
    if (resumen.isBlank()) {
      resumen = respaldo.resumen();
    }
    if (causa.isBlank()) {
      causa = respaldo.causaProbable();
    }
    if (recomendacion.isBlank()) {
      recomendacion = respaldo.recomendacion();
    }
    if (pasos.isEmpty()) {
      pasos = respaldo.pasosRecomendados();
    }

    return new SugerenciaIa(categoria, prioridad, resumen, causa, recomendacion, pasos, confianza);
  }

  private JsonNode parsearJson(String contenido) {
    String limpio = contenido == null ? "" : contenido.strip();

    if (limpio.startsWith("```")) {
      int salto = limpio.indexOf('\n');
      if (salto > 0) {
        limpio = limpio.substring(salto + 1);
      }
      if (limpio.endsWith("```")) {
        limpio = limpio.substring(0, limpio.length() - 3);
      }
      limpio = limpio.strip();
    }

    int inicio = limpio.indexOf('{');
    int fin = limpio.lastIndexOf('}');
    if (inicio >= 0 && fin > inicio) {
      limpio = limpio.substring(inicio, fin + 1);
    }

    try {
      return objectMapper.readTree(limpio);
    } catch (RuntimeException ex) {
      throw new IaNoDisponibleException("OpenAI devolvió un JSON inválido", ex);
    }
  }

  private Categoria resolverCategoria(String nombre, List<Categoria> categorias) {
    String buscado = normalizar(nombre);
    if (buscado.isBlank()) {
      return null;
    }
    return categorias.stream()
        .filter(categoria -> normalizar(categoria.getNombre()).equals(buscado))
        .findFirst()
        .or(() -> categorias.stream()
            .filter(categoria -> {
              String actual = normalizar(categoria.getNombre());
              return actual.contains(buscado) || buscado.contains(actual);
            })
            .findFirst())
        .orElse(null);
  }

  private PrioridadIncidencia parsearPrioridad(String valor) {
    String limpio = normalizar(valor).toUpperCase(Locale.ROOT);
    try {
      return PrioridadIncidencia.valueOf(limpio);
    } catch (IllegalArgumentException ex) {
      return PrioridadIncidencia.MEDIA;
    }
  }

  private List<String> leerPasos(JsonNode nodo) {
    if (nodo == null || !nodo.isArray()) {
      return List.of();
    }
    List<String> pasos = new ArrayList<>();
    for (JsonNode paso : nodo) {
      String texto = limitar(paso.asString(""), 300);
      if (!texto.isBlank()) {
        pasos.add(texto);
      }
      if (pasos.size() == 5) {
        break;
      }
    }
    return List.copyOf(pasos);
  }

  private double limitarConfianza(double valor) {
    if (Double.isNaN(valor)) {
      return 0.5;
    }
    return Math.max(0.0, Math.min(1.0, valor));
  }

  private String limitar(String valor, int maximo) {
    String limpio = valor == null ? "" : valor.strip();
    return limpio.length() <= maximo ? limpio : limpio.substring(0, maximo);
  }

  private String normalizar(String valor) {
    if (valor == null) {
      return "";
    }
    return Normalizer.normalize(valor.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
        .replaceAll("\\p{M}", "")
        .strip();
  }

  // -------------------------------------------------------------------------
  // Persistencia y trazabilidad
  // -------------------------------------------------------------------------

  private void registrarHistorial(Incidencia incidencia, Resultado resultado) {
    HistorialIncidencia historial = new HistorialIncidencia();
    historial.setIncidencia(incidencia);
    historial.setActorTipo(ActorTipo.SISTEMA);
    historial.setComentario(String.format(
        "Análisis IA (%s · %s): categoría sugerida «%s», prioridad %s, confianza %.0f%%.",
        resultado.origen(),
        resultado.modelo(),
        resultado.sugerencia().categoria().getNombre(),
        resultado.sugerencia().prioridad(),
        resultado.sugerencia().confianza() * 100));
    historialRepository.save(historial);
  }

  private String serializarPasos(List<String> pasos) {
    try {
      return objectMapper.writeValueAsString(pasos);
    } catch (RuntimeException ex) {
      log.warn("No se pudieron serializar los pasos recomendados", ex);
      return "[]";
    }
  }

  private List<String> deserializarPasos(String json) {
    if (json == null || json.isBlank()) {
      return List.of();
    }
    try {
      String[] pasos = objectMapper.readValue(json, String[].class);
      return List.of(pasos);
    } catch (RuntimeException ex) {
      log.warn("No se pudieron leer los pasos recomendados", ex);
      return List.of();
    }
  }

  private AnalisisIaResponseDTO construirRespuesta(AnalisisIa entidad, Resultado resultado) {
    SugerenciaIa sugerencia = resultado.sugerencia();
    return new AnalisisIaResponseDTO(
        entidad != null ? entidad.getId() : null,
        entidad != null && entidad.getIncidencia() != null ? entidad.getIncidencia().getId() : null,
        sugerencia.categoria().getNombre(),
        sugerencia.categoria().getId(),
        sugerencia.prioridad().name(),
        sugerencia.resumen(),
        sugerencia.causaProbable(),
        sugerencia.recomendacion(),
        sugerencia.pasosRecomendados(),
        sugerencia.confianza(),
        resultado.modelo(),
        resultado.origen().name(),
        resultado.tokensEntrada(),
        resultado.tokensSalida(),
        resultado.latenciaMs(),
        resultado.advertencia(),
        entidad != null ? entidad.getFechaCreacion() : null);
  }

  private AnalisisIaResponseDTO construirRespuestaDesdeEntidad(AnalisisIa entidad) {
    return new AnalisisIaResponseDTO(
        entidad.getId(),
        entidad.getIncidencia() != null ? entidad.getIncidencia().getId() : null,
        entidad.getCategoriaSugeridaNombre(),
        entidad.getCategoriaSugerida() != null ? entidad.getCategoriaSugerida().getId() : null,
        entidad.getPrioridadSugerida().name(),
        entidad.getResumen(),
        entidad.getCausaProbable(),
        entidad.getRecomendacion(),
        deserializarPasos(entidad.getPasosRecomendados()),
        entidad.getConfianza(),
        entidad.getModelo(),
        entidad.getOrigen().name(),
        entidad.getTokensEntrada(),
        entidad.getTokensSalida(),
        entidad.getLatenciaMs(),
        entidad.getAdvertencia(),
        entidad.getFechaCreacion());
  }
}
