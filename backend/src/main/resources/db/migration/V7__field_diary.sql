-- Diario de campo: leitura manual de pluviometro e atividades de manejo.
-- A leitura manual NAO substitui a serie automatica (ClimateSource.NASA_POWER):
-- fica em tabela propria para comparacao/calibracao com rastreabilidade.
CREATE TABLE IF NOT EXISTS manual_rain_readings (
    id            UUID PRIMARY KEY,
    plot_id       UUID NOT NULL REFERENCES plots(id) ON DELETE CASCADE,
    reading_date  DATE NOT NULL,
    rain_mm       NUMERIC(8,2) NOT NULL,
    note          VARCHAR(240),
    recorded_by   UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_manual_rain UNIQUE (plot_id, reading_date)
);
CREATE INDEX IF NOT EXISTS idx_manual_rain_plot_date ON manual_rain_readings(plot_id, reading_date DESC);

CREATE TABLE IF NOT EXISTS field_activities (
    id             UUID PRIMARY KEY,
    plot_id        UUID NOT NULL REFERENCES plots(id) ON DELETE CASCADE,
    activity_date  DATE NOT NULL,
    type           VARCHAR(24) NOT NULL,
    product        VARCHAR(120),
    note           VARCHAR(500),
    recorded_by    UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_field_activities_plot_date ON field_activities(plot_id, activity_date DESC);
