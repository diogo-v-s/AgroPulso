-- ============================================================
-- AgroPulso - schema inicial
-- ============================================================

CREATE TABLE users (
    id            UUID PRIMARY KEY,
    name          VARCHAR(120) NOT NULL,
    email         VARCHAR(180) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'PRODUTOR',
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE refresh_tokens (
    id         UUID PRIMARY KEY,
    user_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);

CREATE TABLE properties (
    id         UUID PRIMARY KEY,
    owner_id   UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name       VARCHAR(120) NOT NULL,
    address    VARCHAR(255),
    latitude   NUMERIC(10,7),
    longitude  NUMERIC(10,7),
    city       VARCHAR(120),
    state      VARCHAR(2),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_properties_owner ON properties(owner_id);

CREATE TABLE property_members (
    id          UUID PRIMARY KEY,
    property_id UUID NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uq_property_member UNIQUE (property_id, user_id)
);

CREATE TABLE crops (
    id                  UUID PRIMARY KEY,
    name                VARCHAR(80) NOT NULL UNIQUE,
    base_temp_c         NUMERIC(5,2) NOT NULL,
    max_stress_temp_c   NUMERIC(5,2) NOT NULL,
    min_stress_temp_c   NUMERIC(5,2) NOT NULL,
    reference_rain14d   NUMERIC(8,2) NOT NULL,
    reference_rain30d   NUMERIC(8,2) NOT NULL,
    cycle_days          INTEGER NOT NULL
);

CREATE TABLE plots (
    id            UUID PRIMARY KEY,
    property_id   UUID NOT NULL REFERENCES properties(id) ON DELETE CASCADE,
    name          VARCHAR(120) NOT NULL,
    area_ha       NUMERIC(12,2),
    latitude      NUMERIC(10,7),
    longitude     NUMERIC(10,7),
    crop_id       UUID REFERENCES crops(id) ON DELETE SET NULL,
    planting_date DATE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_plots_property ON plots(property_id);

CREATE TABLE climate_readings (
    id                 UUID PRIMARY KEY,
    plot_id            UUID NOT NULL REFERENCES plots(id) ON DELETE CASCADE,
    source             VARCHAR(20) NOT NULL,
    reading_date       DATE NOT NULL,
    temp_avg           NUMERIC(6,2),
    temp_max           NUMERIC(6,2),
    temp_min           NUMERIC(6,2),
    precipitation_mm   NUMERIC(8,2),
    humidity_pct       NUMERIC(6,2),
    solar_radiation_mj NUMERIC(8,2),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_reading UNIQUE (plot_id, source, reading_date)
);
CREATE INDEX idx_readings_plot_date ON climate_readings(plot_id, reading_date DESC);

CREATE TABLE indicators (
    id                  UUID PRIMARY KEY,
    plot_id             UUID NOT NULL REFERENCES plots(id) ON DELETE CASCADE,
    calculated_date     DATE NOT NULL,
    gdd_accumulated     NUMERIC(10,2),
    heat_stress_days    INTEGER,
    cold_stress_days    INTEGER,
    rain14d_mm          NUMERIC(10,2),
    rain30d_mm          NUMERIC(10,2),
    dry_days            INTEGER,
    forecast_rain7d_mm  NUMERIC(10,2),
    status              VARCHAR(16) NOT NULL,
    calculated_at       TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_indicator UNIQUE (plot_id, calculated_date)
);
CREATE INDEX idx_indicators_plot_date ON indicators(plot_id, calculated_date DESC);

CREATE TABLE alert_rules (
    id              UUID PRIMARY KEY,
    plot_id         UUID NOT NULL REFERENCES plots(id) ON DELETE CASCADE,
    type            VARCHAR(24) NOT NULL,
    threshold_value NUMERIC(10,2) NOT NULL,
    window_days     INTEGER,
    severity        VARCHAR(16) NOT NULL,
    enabled         BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE INDEX idx_rules_plot ON alert_rules(plot_id);

CREATE TABLE alerts (
    id         UUID PRIMARY KEY,
    plot_id    UUID NOT NULL REFERENCES plots(id) ON DELETE CASCADE,
    rule_id    UUID REFERENCES alert_rules(id) ON DELETE SET NULL,
    type       VARCHAR(24) NOT NULL,
    severity   VARCHAR(16) NOT NULL,
    title      VARCHAR(180) NOT NULL,
    message    TEXT,
    alert_date DATE NOT NULL,
    status     VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_alert UNIQUE (plot_id, type, alert_date)
);
CREATE INDEX idx_alerts_plot_date ON alerts(plot_id, alert_date DESC);

CREATE TABLE audit_logs (
    id         UUID PRIMARY KEY,
    user_id    UUID REFERENCES users(id) ON DELETE SET NULL,
    action     VARCHAR(60) NOT NULL,
    entity     VARCHAR(60),
    entity_id  VARCHAR(255),
    metadata   TEXT,
    ip_address VARCHAR(45),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_audit_user_date ON audit_logs(user_id, created_at DESC);
