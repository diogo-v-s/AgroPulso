package com.agropulso.integration;

import com.agropulso.integration.model.ForecastPoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Provedor real de previsao via OpenWeather.
 * So e ativado quando integration.openweather.proactive-enabled=true E a chave e valida.
 * Ate la, o MockForecastProvider cuida do desenvolvimento/demo.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "integration.openweather.proactive-enabled", havingValue = "true")
public class OpenWeatherForecastProvider implements ForecastProvider {

    private final OpenWeatherClient client;

    public OpenWeatherForecastProvider(OpenWeatherClient client) {
        this.client = client;
    }

    @Override
    public String source() { return "OPENWEATHER"; }

    @Override
    public List<ForecastPoint> forecast(BigDecimal latitude, BigDecimal longitude) {
        return client.forecast(latitude, longitude);
    }
}
