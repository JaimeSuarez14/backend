package com.incidencia.backend.ia.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configuración de la integración con la API de OpenAI.
 * La API key nunca debe escribirse en el repositorio: se lee de la variable
 * de entorno OPENAI_API_KEY (ver application.properties).
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "openai")
public class OpenAiProperties {

  private String apiKey = "";

  private String baseUrl = "https://api.openai.com/v1";

  private String model = "gpt-4o-mini";

  private double temperature = 0.2;

  /** 0 = no enviar límite explícito. */
  private int maxTokens = 900;

  private Duration timeout = Duration.ofSeconds(45);

  /** Si OpenAI falla o no está configurado, usar el clasificador local. */
  private boolean fallbackEnabled = true;

  public boolean isConfigurada() {
    return apiKey != null && !apiKey.isBlank();
  }
}
