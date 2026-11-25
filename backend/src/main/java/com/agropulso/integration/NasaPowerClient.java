package com.agropulso.integration;

import com.agropulso.integration.model.DailyClimate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Component
public class NasaPowerClient {

    private static final String PARAMETERS = "T2M,T2M_MAX,T2M_MIN,PRECTOTCORR,ALLSKY_SFC_SW_DWN";

    private final RestClient restClient;

    public NasaPowerClient(@Value("${integration.nasa-power.base-url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    public List<DailyClimate> fetchHistory(BigDecimal latitude, BigDecimal longitude,
                                           LocalDate from, LocalDate to) {
        String uri = UriComponentsBuilder.fromPath("/api/temporal/daily/point")
                .queryParam("parameters", PARAMETERS)
                .queryParam("community", "AG")
                .queryParam("longitude", longitude.toPlainString())
                .queryParam("latitude", latitude.toPlainString())
                .queryParam("start", from.format(DateTimeFormatter.BASIC_ISO_DATE))
                .queryParam("end", to.format(DateTimeFormatter.BASIC_ISO_DATE))
                .queryParam("format", "JSON")
                .toUriString();
        try {
            JsonNode root = restClient.get().uri(uri).retrieve().body(JsonNode.class);
            return parse(root);
        } catch (Exception e) {
            log.warn("Falha ao consultar NASA POWER: {}", e.getMessage());
            return List.of();
        }
    }

    private List<DailyClimate> parse(JsonNode root) {
        if (root == null) return List.of();
        JsonNode parameterNode = root.path("properties").path("parameter");
        Map<String, JsonNode> params = new HashMap<>();
        parameterNode.properties().forEach(entry -> params.put(entry.getKey(), entry.getValue()));

        Set<String> dates = new TreeSet<>();
        params.values().forEach(node -> node.properties().forEach(e -> dates.add(e.getKey())));

        List<DailyClimate> result = new ArrayList<>();
        for (String key : dates) {
            LocalDate date;
            try {
                date = LocalDate.parse(key, DateTimeFormatter.BASIC_ISO_DATE);
            } catch (Exception e) {
                continue;
            }
            result.add(new DailyClimate(
                    date,
                    value(params, "T2M", key),
                    value(params, "T2M_MAX", key),
                    value(params, "T2M_MIN", key),
                    value(params, "PRECTOTCORR", key),
                    value(params, "ALLSKY_SFC_SW_DWN", key)));
        }
        return result;
    }

    private BigDecimal value(Map<String, JsonNode> params, String name, String dateKey) {
        JsonNode node = params.get(name);
        if (node == null) return null;
        JsonNode value = node.get(dateKey);
        if (value == null || !value.isNumber()) return null;
        double number = value.asDouble();
        if (number <= -900) return null; // NASA usa -999 para dado ausente
        return BigDecimal.valueOf(number);
    }
}
