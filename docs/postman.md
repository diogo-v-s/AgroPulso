# Postman — importar, configurar e testar

## 1. Arquivos prontos

| Arquivo | O que é |
|---|---|
| `setup/AgroPulso.postman_collection.json` | Coleção com 25 requests em 7 pastas (inclui diário de campo e janelas de pulverização) |
| `setup/AgroPulso.postman_environment.json` | Environment "AgroPulso - Local" com as variáveis |
| `setup/newman-report.html` | Relatório da última execução (abrir no navegador) |

## 2. Importar no Postman (UI)

1. Abra o **Postman**
2. Clique em **Import** (canto superior esquerdo)
3. Arraste **os dois arquivos** (`...collection.json` e `...environment.json`) ou use **Choose Files**
4. Confirme — você verá:
   - Collection: **AgroPulso API**
   - Environment: **AgroPulso - Local** (selecione-o no dropdown do canto superior direito)

## 3. Configurar

No dropdown de environment (canto superior direito), selecione **AgroPulso - Local**. A variável `baseUrl` já vem como `http://localhost:8080`.

### Variáveis

| Variável | Preenchida automaticamente? | Observação |
|---|---|---|
| `baseUrl` | ✅ manual (já vem certa) | mude se a API estiver em outra porta/host |
| `accessToken` | ✅ pelos scripts | não precisa colar nada |
| `refreshToken` | ✅ pelos scripts | não precisa colar nada |
| `cropId` | ✅ pelo request `Culturas → Listar` | captura a primeira cultura |
| `propertyId` | ✅ por `Propriedades → Criar` | |
| `plotId` | ✅ por `Talhoes → Criar` | |

## 4. Ordem de execução (importante)

Rode **em ordem**, de cima para baixo. Os requests dependem dos anteriores:

1. **Auth → Register** (cria usuário aleatório) **ou Login** (usa `diogo@agropulso.test` / `senha12345` — é ADMIN)
2. **Auth → Refresh**, **Me**, **Logout**
3. **Culturas → Listar** (captura `cropId`) → **Buscar por id**
4. **Propriedades → Listar → Criar** (captura `propertyId`) → **Buscar → Listar talhoes**
5. **Talhoes → Criar** (captura `plotId`) → **Buscar → Indicadores**
6. **Alertas e Dashboard**
7. **Ingestao (ADMIN)** — exige o token do `diogo`

> Use **Run collection** (botão no topo da collection) para executar tudo em sequência automaticamente.

### Credenciais de teste

```
ADMIN:     diogo@agropulso.test     / senha12345
PRODUTOR:  produtor@agropulso.test  / senha12345
```

## 5. O que foi validado (Newman)

Execução em 24/11/2026 contra a API rodando:

| Métrica | Resultado |
|---|---|
| Requests | **18** |
| Assertions | **36** |
| Falhas | **0** |
| Duração | ~27 s |
| Max response time | ~15 s (ingestão NASA POWER — chamada externa) |

Assertions aplicadas a **todos** os requests:
- `Sem erro 5xx` — status < 500
- `Tempo de resposta < 30s`

Scripts de captura: `Register`, `Login`, `Refresh` (tokens), `Culturas → Listar` (`cropId`), `Propriedades → Criar` (`propertyId`), `Talhoes → Criar` (`plotId`).

## 6. Rodar pelo terminal (Newman)

```powershell
# instalar (uma vez)
npm install -g newman newman-reporter-htmlextra

# executar
$global = (npm root -g).Replace('\','/')
node "$global/newman/bin/newman.js" run `
  "C:\Projetos Diogo\AgroPulso\setup\AgroPulso.postman_collection.json" `
  -e "C:\Projetos Diogo\AgroPulso\setup\AgroPulso.postman_environment.json" `
  --reporters cli,htmlextra `
  --reporter-htmlextra-export "C:\Projetos Diogo\AgroPulso\setup\newman-report.html"
```

> No Windows, chame o newman via `node ...newman.js` direto — o wrapper `.ps1` do npm não resolve o reporter `htmlextra`.

## 7. Solução de problemas

| Sintoma | Causa / solução |
|---|---|
| `401 Unauthorized` | Rode **Login** primeiro; verifique se o environment está selecionado |
| `403 Forbidden` em Ingestão | Use o usuário **diogo** (ADMIN), não o produtor aleatório |
| `500` em `Culturas → Buscar por id` | Rode **Culturas → Listar** antes para capturar `cropId` |
| Variáveis vazias | Certifique-se de que o environment "AgroPulso - Local" está ativo |
| API não responde | Verifique `docker ps` e se `mvnw spring-boot:run` está rodando |
