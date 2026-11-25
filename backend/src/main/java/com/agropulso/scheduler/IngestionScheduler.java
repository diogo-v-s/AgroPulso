package com.agropulso.scheduler;

import com.agropulso.service.ClimateIngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
@RequiredArgsConstructor
public class IngestionScheduler {

    private final ClimateIngestionService ingestionService;
    private final AtomicBoolean running = new AtomicBoolean(false);

    @Scheduled(cron = "0 0 6 * * *")
    public void ingestHistory() {
        run(ingestionService::ingestHistoryForAll, "historico");
    }

    @Scheduled(cron = "0 0 */6 * * *")
    public void ingestForecast() {
        run(ingestionService::ingestForecastForAll, "previsao");
    }

    private void run(Runnable task, String label) {
        if (!running.compareAndSet(false, true)) {
            log.warn("Ingestao de {} ja em andamento - ignorando execucao", label);
            return;
        }
        try {
            log.info("Iniciando ingestao de {}", label);
            task.run();
            log.info("Ingestao de {} concluida", label);
        } catch (Exception e) {
            log.error("Erro na ingestao de {}: {}", label, e.getMessage());
        } finally {
            running.set(false);
        }
    }
}
