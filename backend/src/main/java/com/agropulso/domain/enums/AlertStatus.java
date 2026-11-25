package com.agropulso.domain.enums;

public enum AlertStatus {
    OPEN,
    ACKNOWLEDGED,
    RESOLVED;

    /**
     * Ciclo: ABERTO -> RECONHECIDO -> RESOLVIDO.
     * Reabertura (RESOLVIDO/RECONHECIDO -> ABERTO) e permitida quando a condicao volta a se agravar.
     * Status igual eh tratado como no-op pelo servico (idempotencia).
     */
    public boolean canTransitionTo(AlertStatus target) {
        if (target == null || this == target) return false;
        return switch (this) {
            case OPEN -> target == ACKNOWLEDGED || target == RESOLVED;
            case ACKNOWLEDGED -> target == RESOLVED || target == OPEN;
            case RESOLVED -> target == OPEN;
        };
    }
}
