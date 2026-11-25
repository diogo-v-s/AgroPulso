package com.agropulso.integration;

import com.agropulso.integration.model.ForecastPoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Previsao deterministica POR COORDENADAS para desenvolvimento/demo.
 * Talhoes em regioes (lat/lon) diferentes recebem cenarios diferentes:
 * regioes mais quentes/seccas geram calor e seca; regioes mais frias/umedas
 * geram risco de geada e chuva. Assim o mapa mostra status distintos por talhao.
 * Ativado por padrao; desativado quando proactive-enabled=true (OpenWeather real).
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "integration.openweather.proactive-enabled", havingValue = "false", matchIfMissing = true)
public class MockForecastProvider implements ForecastProvider {

    private record ClimateProfile(double heatBias, double humidityBias, double rainBias, int heavyRainDay) {}

    @Override
    public String source() { return "MOCK_FORECAST"; }

    @Override
    public List<ForecastPoint> forecast(BigDecimal latitude, BigDecimal longitude) {
        double lat = latitude == null ? -23.3 : latitude.doubleValue();
        double lon = longitude == null ? -51.1 : longitude.doubleValue();
        log.debug("Previsao MOCK para lat={}, lon={}", lat, lon);

        ClimateProfile profile = climateProfile(lat, lon);

        List<ForecastPoint> points = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int day = 0; day < 7; day++) {
            LocalDate date = today.plusDays(day);
            double temp = round(30.0 + profile.heatBias() + Math.sin(day * 0.9) * 3.0);
            double humidity = round(55.0 - profile.humidityBias() + Math.cos(day) * 8.0);
            double rain = (day == profile.heavyRainDay()) ? round(80.0 + profile.rainBias()) : 0.0;
            // Variaveis de manejo: vento 1..8 m/s e probabilidade de chuva (0..100%)
            double wind = round(1.0 + Math.abs(Math.sin(day * 1.3 + lon)) * 7.0);
            double pop = (day == profile.heavyRainDay()) ? 85.0
                    : round(Math.abs(Math.cos(day * 0.7 + lat)) * 25.0);
            points.add(new ForecastPoint(date.atTime(12, 0),
                    BigDecimal.valueOf(temp), BigDecimal.valueOf(humidity), BigDecimal.valueOf(rain),
                    BigDecimal.valueOf(wind), BigDecimal.valueOf(pop)));
        }
        return points;
    }

    /** Perfil climatico sintetizado das coordenadas (deterministico, sem estado compartilhado). */
    private ClimateProfile climateProfile(double lat, double lon) {
        double heat = Math.max(0, Math.min(12, (lat + 30.0) * 1.2 + Math.abs(lon + 51.0) * 0.5));
        double humidityBias = heat * 1.5;
        double rainBias = Math.abs(lon + 51.0) * 2.0;
        int heavyRainDay = 2 + ((int) Math.abs(lat * 10)) % 4;
        return new ClimateProfile(heat, humidityBias, rainBias, heavyRainDay);
    }

    private double round(double v) {
        return BigDecimal.valueOf(v).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}
