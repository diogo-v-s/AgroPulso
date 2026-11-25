# CI — GitHub Actions

## O que o workflow faz

`.github/workflows/ci.yml` — dispara a cada **push** ou **pull request** na branch `main`:

| Job | O que faz |
|---|---|
| `backend-tests` | Setup Java 21 (Temurin, cache Maven) → `./mvnw -B test` (unitários + Testcontainers) → sobe relatório Surefire como artifact |
| `frontend-tests` | Setup Node 22 (cache npm) → `npm ci` → `npx ng test --watch=false` |
| `build-images` | Só roda se os testes passarem → build das imagens backend e frontend com cache Buildx |

`concurrency` cancela execuções antigas da mesma branch para não desperdiçar tempo.

> O runner `ubuntu-latest` do GitHub já tem Docker, então os testes Testcontainers funcionam sem config extra.

## O que você precisa fazer (uma vez)

1. Crie um repositório **novo e vazio** no GitHub (ex: `agropulso`)
2. No terminal, dentro de `C:\Projetos Diogo\AgroPulso`:

```powershell
git remote add origin https://github.com/<SEU-USUARIO>/agropulso.git
git push -u origin main
```

3. Abra o repo no GitHub → aba **Actions** → o workflow `CI` já vai aparecer rodando

## Verificando o resultado

- ✅ **Verde**: todos os testes passaram e as imagens buildaram
- ❌ **Vermelho**: clique no job falho → expanda o step para ver o log
- O relatório dos testes backend fica em **Artifacts** (`backend-surefire-reports`)

## Badge

Adicione no topo do `README.md` (substituindo `<SEU-USUARIO>`):

```markdown
[![CI](https://github.com/<SEU-USUARIO>/agropulso/actions/workflows/ci.yml/badge.svg)](https://github.com/<SEU-USUARIO>/agropulso/actions/workflows/ci.yml)
```

## Segredos

- O `.env` (com a chave da OpenWeather) **não é versionado** — está no `.gitignore`
- O CI não precisa de segredos: a chave só é usada em runtime, via variável de ambiente
- `.env.example` documenta as variáveis sem expor valores

## Validação local (antes do push)

```powershell
# Backend (Docker deve estar rodando p/ Testcontainers)
cd backend; .\mvnw.cmd -B test

# Frontend
cd frontend; npx ng test --watch=false

# Build das imagens
docker compose build

# YAML do workflow validado com parser yaml
```
