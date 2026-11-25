-- Campos de previsao para alertas proativos
ALTER TABLE indicators
    ADD COLUMN IF NOT EXISTS forecast_temp_max NUMERIC(6,2),
    ADD COLUMN IF NOT EXISTS forecast_temp_min NUMERIC(6,2),
    ADD COLUMN IF NOT EXISTS forecast_dry_days INTEGER,
    ADD COLUMN IF NOT EXISTS forecast_humidity NUMERIC(6,2);
