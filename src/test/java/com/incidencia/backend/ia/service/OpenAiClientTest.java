package com.incidencia.backend.ia.service;

import com.incidencia.backend.ia.config.OpenAiProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenAiClientTest {

  private static final String URL = "https://api.openai.com/v1/chat/completions";

  @Test
  void enviaElPromptEnFormatoJsonYParseaLosTokens() {
    RestClient.Builder builder = RestClient.builder().baseUrl("https://api.openai.com/v1");
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    RestClient restClient = builder.build();

    server.expect(requestTo(URL))
        .andExpect(method(HttpMethod.POST))
        .andExpect(request -> {
          String body = ((MockClientHttpRequest) request).getBodyAsString();
          assertTrue(body.contains("\"model\":\"gpt-4o-mini\""), body);
          assertTrue(body.contains("\"response_format\":{\"type\":\"json_object\"}"), body);
          assertTrue(body.contains("\"role\":\"system\""), body);
          assertTrue(body.contains("\"role\":\"user\""), body);
        })
        .andRespond(withSuccess("""
            {"choices":[{"message":{"content":"{\\"categoria\\":\\"Red\\",\\"prioridad\\":\\"ALTA\\"}"}}],
             "usage":{"prompt_tokens":12,"completion_tokens":8}}
            """, MediaType.APPLICATION_JSON));

    OpenAiProperties properties = new OpenAiProperties();
    OpenAiClient client = new OpenAiClient(restClient, properties);

    OpenAiClient.OpenAiCompletion resultado = client.completar("prompt del sistema", "prompt del usuario");

    assertEquals("{\"categoria\":\"Red\",\"prioridad\":\"ALTA\"}", resultado.contenido());
    assertEquals(12, resultado.tokensEntrada());
    assertEquals(8, resultado.tokensSalida());
    server.verify();
  }

  @Test
  void convierteUnErrorHttpEnIaNoDisponible() {
    RestClient.Builder builder = RestClient.builder().baseUrl("https://api.openai.com/v1");
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    RestClient restClient = builder.build();

    server.expect(requestTo(URL))
        .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
            .contentType(MediaType.APPLICATION_JSON)
            .body("{\"error\":{\"message\":\"Invalid API key\"}}"));

    OpenAiClient client = new OpenAiClient(restClient, new OpenAiProperties());

    IaNoDisponibleException error = assertThrows(IaNoDisponibleException.class,
        () -> client.completar("sistema", "usuario"));

    assertTrue(error.getMessage().contains("401"));
  }
}
