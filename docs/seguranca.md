# Auditoria e endurecimento de segurança

## Correção implementada nesta sessão

### Histórico de login/auditoria à prova de falha
`AuthService` — `recordSafe()` e `auditSafe()` envolvem `LoginHistoryService.record()` e `auditLogRepository.save()` em `try/catch`, logando `WARN` sem propagar. Antes, uma falha no banco ao gravar o log mascarava o 401 ou impedia um login correto.

### Mensagens de erro seguras (code review)
`ApiExceptionHandler` — revisado para garantir que **nenhum detalhe técnico** chega ao usuário:

| Situação | Antes | Depois |
|---|---|---|
| `ResponseStatusException` | repassava `ex.getReason()` literal | mensagem genérica por status; motivo original vai para o log |
| 500 | "Erro interno. Referência: ..." | mensagem orientando a tentar de novo e contatar suporte com o código |
| `DataIntegrityViolationException` | "Registro duplicado ou violacao de integridade" | mensagem amigável |
| `AccessDeniedException` | "Acesso negado" | mensagem mais clara |

Todas as respostas incluem `referenceId` (quando aplicável). O stack completo e o motivo real ficam **apenas no log do servidor**, correlacionados por esse ID. O front (`error-message.ts`) exibe a mensagem segura e, quando há ref, mostra "(Código: ...)" para o usuário informar ao suporte.

### Login com Google — correções
- Client ID corrigido (havia sido copiado com dígitos/letras trocados)
- `findOrCreateUser()` tolera concorrência de duplo clique (race condition / `ObjectOptimisticLockingFailureException`)

## Auditoria completa (acheados e tratamento)

| ID | Severidade | Achado | Status |
|---|---|---|---|
| F1 | CRÍTICA | `JWT_SECRET` com default fraco | ✅ Corrigido — sem fallback + validação no startup |
| F2 | ALTA | Usuário desativado continuava autenticado | ✅ Corrigido — filtro e `refresh()` verificam `isEnabled()` |
| F3 | MÉD-ALTA | Race condition no refresh token | ⚠️ Pendente |
| F4 | MÉDIA | `ex.getMessage()` vazado em 500 | ✅ Corrigido (reforçado nesta sessão) |
| F5 | MÉDIA | Sem rate limiting em `/login` | ⚠️ Pendente |
| F6 | MÉD-BAIXA | API key da OpenWeather vazável no log | ✅ Corrigido |
| F7 | BAIXA | `X-Forwarded-For` confiado cegamente | ℹ️ Impacto forense apenas |

### Confirmados corretos
- IDOR / isolamento multi-tenant, injeção JPQL, DTOs sem segredos, CSRF/CORS, BCrypt, refresh token com hash.

## Pendências antes de produção
1. F3 — lock atômico no refresh + detecção de reuso
2. F5 — rate limiting/lockout no login
3. Timeouts nos `RestClient` externos
4. Lock compartilhado entre scheduler e ingestion manual
