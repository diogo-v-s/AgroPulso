# Autenticação — login, cadastro e Google

## Cadastro (tela `/register`)

Formulário completo, sem popup:
- **Nome completo** * — obrigatório (mín. 2)
- **E-mail** * — obrigatório e validado
- **Senha** * — obrigatória (mín. 8), com botão exibir/ocultar
- **Confirmar senha** * — deve igualar a senha (validação no front e no back)
- **Telefone** — opcional (salvo no campo `phone` do usuário, migration V8)
- **Aceite dos termos** — obrigatório para habilitar o botão

Campos obrigatórios marcados com `*`; opcionais marcados como `(opcional)`.

Backend: `POST /api/auth/register` com `RegisterRequest` (name, email, password, confirmPassword, phone).

## Login

- `POST /api/auth/login` — e-mail + senha
- `POST /api/auth/refresh` — rotação do refresh token
- `POST /api/auth/logout`
- `GET /api/auth/me`

Histórico de login (`login_history`) e auditoria (`audit_logs`) são **best-effort**: falha ao gravar não impede autenticação nem mascara o 401/403 original.

## Login com Google

Fluxo **Google Identity Services** (token no front, validação no back):

```
Botão do Google (front) → ID token → POST /api/auth/google → back valida → nosso JWT
```

### Backend
- `GET /api/auth/google/client-id` — expõe o Client ID publicamente (o front busca daqui)
- `POST /api/auth/google` — valida o ID token (`TokenVerifier` do google-auth-library), cria ou busca o usuário pelo e-mail verificado e emite nosso JWT
- Usuários criados via Google recebem senha aleatória de 256 bits (nunca usada) e perfil `PRODUTOR`
- Config: `GOOGLE_CLIENT_ID` (variável de ambiente)

### Frontend
- A tela de login carrega o script `https://accounts.google.com/gsi/client`, busca o Client ID no back e renderiza o botão
- `auth.service.ts`: `googleClientId()` e `loginWithGoogle(idToken)`
- Tipagem em `src/types/google.d.ts`

### Google Cloud Console
- Tipo: **Aplicativo da Web**
- Origens JavaScript autorizadas: `http://localhost:4200`, `http://localhost`, `https://agropulso-frontend.onrender.com`
- URIs de redirecionamento: as mesmas URLs
- Client ID: `1075316417481-mpancok2di8adsaoiub71pd7v3int1vr.apps.googleusercontent.com`
- **Client Secret não é usado** neste fluxo

> Configurações novas do Google podem levar de minutos a horas para propagar. O back trata falha de validação com 401 amigável.

## Segurança
Ver `docs/seguranca.md`.
