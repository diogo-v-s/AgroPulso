package com.agropulso.integration;

import com.agropulso.integration.model.ForecastPoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class OpenWeatherClient {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final RestClient restClient;
    private final String apiKey;

    public OpenWeatherClient(@Value("${integration.openweather.base-url}") String baseUrl,
                             @Value("${integration.openweather.api-key}") String apiKey) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.apiKey = apiKey;
    }

    public List<ForecastPoint> forecast(BigDecimal latitude, BigDecimal longitude) {
        if (apiKey == null || apiKey.isBlank() || apiKey.startsWith("sua-chave")) {
            log.warn("OPENWEATHER_API_KEY nao configurada - previsao sera ignorada");
            return List.of();
        }
        String uri = UriComponentsBuilder.fromPath("/data/2.5/forecast")
                .queryParam("lat", latitude.toPlainString())
                .queryParam("lon", longitude.toPlainString())
                .queryParam("appid", apiKey)
                .queryParam("units", "metric")
                .toUriString();
        try {
            JsonNode root = restClient.get().uri(uri).retrieve().body(JsonNode.class);
            return parse(root);
        } catch (Exception e) {
            // Nunca logar a URI completa: ela contem a API key (appid)
            log.warn("Falha ao consultar OpenWeather: {} ({})",
                    e.getClass().getSimpleName(), rootCauseMessage(e));
            return List.of();
        }
    }

    private String rootCauseMessage(Throwable e) {
        Throwable r = e;
        while (r.getCause() != null) r = r.getCause();
        String msg = r.getMessage();
        if (msg == null) return "sem detalhe";
        // Remove qualquer trecho que possa conter a chave, se aparecer na mensagem
        return msg.replace(apiKey, "***");
    }

    private List<ForecastPoint> parse(JsonNode root) {
        List<ForecastPoint> result = new ArrayList<>();
        if (root == null || !root.path("list").isArray()) return result;

        for (JsonNode item : root.path("list")) {
            try {
                LocalDateTime time = LocalDateTime.parse(item.path("dt_txt").asText(), DATE_TIME);
                BigDecimal temp = decimal(item.path("main").path("temp"));
                BigDecimal humidity = decimal(item.path("main").path("humidity"));
                BigDecimal rain = decimal(item.path("rain").path("3h"));
                BigDecimal wind = decimal(item.path("wind").path("speed")); // m/s
                BigDecimal pop = decimal(item.path("pop"));                 // 0..1
                if (pop != null) pop = pop.multiply(BigDecimal.valueOf(100))
                        .setScale(0, RoundingMode.HALF_UP);
                result.add(new ForecastPoint(time, temp, humidity,
                        rain == null ? BigDecimal.ZERO : rain, wind, pop));
            } catch (Exception e) {
                log.debug("Ponto de previsao ignorado: {}", e.getMessage());
            }
        }
        return result;
    }

    private BigDecimal decimal(JsonNode node) {
        return node != null && node.isNumber() ? BigDecimal.valueOf(node.asDouble()) : null;
    }
}
