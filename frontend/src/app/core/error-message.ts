import { ApiError } from './models/api.models';

interface HttpErrorLike {
  error?: ApiError | { message?: string };
}

/**
 * Extrai uma mensagem segura para exibir ao usuario.
 * O backend ja envia mensagens genericas; aqui apenas garantimos um fallback
 * e incluimos o referenceId (quando houver) para o usuario informar ao suporte.
 */
export function errorMessage(error: unknown, fallback: string): string {
  const httpError = error as HttpErrorLike;
  const body = httpError?.error;

  if (body && typeof body === 'object') {
    const msg = 'message' in body ? body.message : undefined;
    const ref = 'referenceId' in body ? body.referenceId : undefined;
    if (msg) return ref ? `${msg} (Código: ${ref})` : msg;
  }
  return fallback;
}
