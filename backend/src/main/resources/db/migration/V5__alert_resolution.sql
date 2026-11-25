-- Ciclo de resolucao de alertas: registro da acao tomada e historico por status
ALTER TABLE alerts
    ADD COLUMN IF NOT EXISTS resolution_note VARCHAR(240),
    ADD COLUMN IF NOT EXISTS resolved_by UUID REFERENCES users(id) ON DELETE SET NULL,
    ADD COLUMN IF NOT EXISTS resolved_at TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_alerts_status_date ON alerts(status, alert_date DESC);
