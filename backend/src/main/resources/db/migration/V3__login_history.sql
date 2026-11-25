-- Historico de autenticacao (login, falha, logout, renovacao)
CREATE TABLE login_history (
    id          UUID PRIMARY KEY,
    user_id     UUID REFERENCES users(id) ON DELETE SET NULL,
    email       VARCHAR(180),
    event       VARCHAR(30) NOT NULL,
    success     BOOLEAN NOT NULL,
    ip_address  VARCHAR(45),
    user_agent  VARCHAR(255),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_login_history_user_date ON login_history(user_id, created_at DESC);
