# Auditoria e endurecimento de segurança

## Correção implementada nesta sessão

### Histórico de login/auditoria à prova de falha
`AuthService` — `recordSafe()` e `auditSafe()` envolvem `LoginHistoryService.record()` e `auditLogRepository.save()` em `try/catch`, logando `WARN` sem propagar. Antes, uma falha no banco ao gravar o log:
- mascarava o `401` de senha errada (virava 500), e
- impedia um **login correto** de emitir tokens.

Testes: `falhaAoGravarHistoricoNaoMascara401DoLogin` e `falhaAoGravarHistoricoNaoImpedeLoginCorreto`.

## Auditoria completa (acheados e tratamento)

| ID | Severidade | Achado | Status |
|---|---|---|---|
| F1 | CRÍTICA | `JWT_SECRET` com default fraco no código | ✅ **Corrigido** — `${JWT_SECRET}` sem fallback + `@PostConstruct` que exige ≥32 chars e falha no startup |
| F2 | ALTA | Usuário desativado continuava autenticado / renovava token | ✅ **Corrigido** — filtro rejeita `!isEnabled()` e `refresh()` também verifica |
| F3 | MÉD-ALTA | Race condition + sem detecção de reuso no refresh token | ⚠️ Pendente (ver abaixo) |
| F4 | MÉDIA | `ex.getMessage()` vazado em 500 | ✅ **Corrigido** — mensagem genérica com `correlationId`; stack só no log |
| F5 | MÉDIA | Sem rate limiting/lockout em `/login` | ⚠️ Pendente (recomendado antes de produção) |
| F6 | MÉD-BAIXA | API key da OpenWeather vazável no log | ✅ **Corrigido** — loga só classe da exceção + mensagem com `appid` mascarado |
| F7 | BAIXA | `X-Forwarded-For` confiado cegamente | ℹ️ Impacto apenas forense hoje |
| F8 | BAIXA | Enumeração de contas no register + side-channel temporal no login | ℹ️ Baixo risco; register pode usar mensagem genérica |
| F9 | INFO | Claim `role` no JWT é ignorado (banco é a fonte) | ✅ Correto por design (defense-in-depth) |

### Itens confirmados corretos
- **IDOR / isolamento multi-tenant**: todas as entradas de ID do cliente passam por `findAccessibleById`/`requireOwner`; nenhum IDOR encontrado
- **Injeção JPQL/SQL**: único `@Query` usa parâmetros nomeados; sem concatenação
- **DTOs**: nenhum expõe `passwordHash` ou `tokenHash`
- **CSRF/CORS**: corretos para API stateless com Bearer
- **BCrypt** para senha; refresh token com 256 bits de entropia salvo só como hash

## Pendências recomendadas antes de produção

1. **F3 — refresh token**: usar `UPDATE ... WHERE revoked_at IS NULL` atômico (ou lock pessimista) e revogar a família de tokens em caso de reuso
2. **F5 — rate limiting**: Bucket4j ou gateway, por IP + e-mail, com bloqueio progressivo
3. **Timeouts nos `RestClient`** (NASA/OpenWeather/Nominatim): hoje não configurados — risco de esgotar threads/conexões com APIs externas lentas
4. **Compartilhar o lock** do `IngestionScheduler` com o endpoint manual de ingestion (evita escrita concorrente)
5. Gerar `JWT_SECRET` forte (ex: `openssl rand -base64 48`) no Render
