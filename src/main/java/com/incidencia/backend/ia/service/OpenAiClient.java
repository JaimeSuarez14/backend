package com.incidencia.backend.ia.service;

import com.incidencia.backend.ia.config.OpenAiProperties;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cliente mínimo para el endpoint Chat Completions de OpenAI.
 * Se usa RestClient (Spring 6.1+) en lugar de un SDK para mantener el
 * proyecto liviano y controlar el formato de la petición.
 */
@Component
@RequiredArgsConstructor
public class OpenAiClient {

  private static final Logger log = LoggerFactory.getLogger(OpenAiClient.class);

  private final RestClient openAiRestClient;
  private final OpenAiProperties properties;

  public OpenAiCompletion completar(String systemPrompt, String userPrompt) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("model", properties.getModel());
    payload.put("temperature", properties.getTemperature());
    if (properties.getMaxTokens() > 0) {
      payload.put("max_completion_tokens", properties.getMaxTokens());
    }
    payload.put("response_format", Map.of("type", "json_object"));
    payload.put("messages", List.of(
        Map.of("role", "system", "content", systemPrompt),
        Map.of("role", "user", "content", userPrompt)));

    long inicio = System.nanoTime();
    JsonNode respuesta;
    try {
      respuesta = openAiRestClient.post()
          .uri("/chat/completions")
          .body(payload)
          .retrieve()
          .body(JsonNode.class);
    } catch (RestClientResponseException ex) {
      log.warn("OpenAI respondió con estado {}: {}", ex.getStatusCode().value(),
          recortar(ex.getResponseBodyAsString()));
      throw new IaNoDisponibleException(
          "OpenAI respondió con estado " + ex.getStatusCode().value(), ex);
    } catch (RestClientException ex) {
      log.warn("No se pudo conectar con OpenAI: {}", ex.getMessage());
      throw new IaNoDisponibleException("No se pudo conectar con el servicio de OpenAI", ex);
    }

    int latenciaMs = (int) ((System.nanoTime() - inicio) / 1_000_000);

    if (respuesta == null) {
      throw new IaNoDisponibleException("OpenAI devolvió una respuesta vacía");
    }

    JsonNode opciones = respuesta.path("choices");
    if (!opciones.isArray() || opciones.size() == 0) {
      throw new IaNoDisponibleException("OpenAI no devolvió ninguna opción de respuesta");
    }

    String contenido = opciones.get(0).path("message").path("content").asString("");
    if (contenido.isBlank()) {
      throw new IaNoDisponibleException("OpenAI devolvió una respuesta sin contenido");
    }

    JsonNode uso = respuesta.path("usage");
    Integer tokensEntrada = uso.has("prompt_tokens") ? uso.path("prompt_tokens").asInt() : null;
    Integer tokensSalida = uso.has("completion_tokens") ? uso.path("completion_tokens").asInt() : null;

    return new OpenAiCompletion(contenido, tokensEntrada, tokensSalida, latenciaMs);
  }

  private String recortar(String texto) {
    if (texto == null) {
      return "";
    }
    return texto.length() <= 500 ? texto : texto.substring(0, 500) + "...";
  }

  public record OpenAiCompletion(
      String contenido,
      Integer tokensEntrada,
      Integer tokensSalida,
      int latenciaMs) {
  }
}
