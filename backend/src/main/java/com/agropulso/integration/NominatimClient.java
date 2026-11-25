package com.agropulso.integration;

import com.agropulso.integration.model.GeoResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.Optional;

@Slf4j
@Component
public class NominatimClient {

    private final RestClient restClient;

    public NominatimClient(@Value("${integration.nominatim.base-url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    public Optional<GeoResult> geocode(String address) {
        if (address == null || address.isBlank()) return Optional.empty();
        String uri = UriComponentsBuilder.fromPath("/search")
                .queryParam("format", "jsonv2")
                .queryParam("limit", 1)
                .queryParam("q", address)
                .toUriString();
        try {
            JsonNode root = restClient.get()
                    .uri(uri)
                    .header("User-Agent", "AgroPulso/1.0 (contato: contato@agropulso.local)")
                    .retrieve()
                    .body(JsonNode.class);
            if (root == null || !root.isArray() || root.isEmpty()) return Optional.empty();
            JsonNode first = root.get(0);
            return Optional.of(new GeoResult(
                    new BigDecimal(first.path("lat").asText()),
                    new BigDecimal(first.path("lon").asText()),
                    first.path("display_name").asText()));
        } catch (Exception e) {
            log.warn("Falha ao geocodificar endereco '{}': {}", address, e.getMessage());
            return Optional.empty();
        }
    }
}
