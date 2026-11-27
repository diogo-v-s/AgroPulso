package com.agropulso.web.exception;

import com.agropulso.web.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Traduz excecoes em respostas seguras.
 *
 * Regra: o cliente recebe SEMPRE uma mensagem genérica e amigável.
 * Detalhes tecnicos (stack, SQL, mensagens internas) ficam APENAS no log do servidor,
 * correlacionados por um referenceId que pode ser informado ao suporte.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static final String MENSAGEM_ERRO_INTERNO =
            "Ocorreu um erro inesperado. Tente novamente em instantes. Se o problema persistir, "
            + "entre em contato com o suporte informando o código de referência.";

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> fields.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "Bad Request",
                "Alguns campos estao invalidos. Confira os dados e tente novamente.",
                request.getRequestURI(), fields);
    }

    /**
     * ResponseStatusException: reasons são tratados como "internos". O cliente recebe
     * mensagem generica por status; o motivo original vai para o log com referenceId.
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> handleResponseStatus(ResponseStatusException ex, HttpServletRequest request) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) status = HttpStatus.INTERNAL_SERVER_ERROR;

        String ref = UUID.randomUUID().toString();
        logInfoComRef(ref, request, "Requisicao rejeitada (" + status.value() + "): " + ex.getReason(), ex);

        String mensagem = mensagemParaStatus(status);
        return build(status, status.getReasonPhrase(), mensagem, request.getRequestURI(), Map.of(), ref);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        String ref = UUID.randomUUID().toString();
        logInfoComRef(ref, request, "Acesso negado", ex);
        return build(HttpStatus.FORBIDDEN, "Forbidden",
                "Voce nao tem permissao para acessar este recurso.", request.getRequestURI(), Map.of(), ref);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleConflict(DataIntegrityViolationException ex, HttpServletRequest request) {
        String ref = UUID.randomUUID().toString();
        logInfoComRef(ref, request, "Violacao de integridade de dados", ex);
        return build(HttpStatus.CONFLICT, "Conflict",
                "Nao foi possivel salvar: o registro ja existe ou esta em uso. Verifique os dados e tente novamente.",
                request.getRequestURI(), Map.of(), ref);
    }

    /** Erros nao tratados: stack completo no log, mensagem generica ao cliente. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
        String ref = UUID.randomUUID().toString();
        log.error("Erro nao tratado [{}] em {}", ref, request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                MENSAGEM_ERRO_INTERNO, request.getRequestURI(), Map.of(), ref);
    }

    private void logInfoComRef(String ref, HttpServletRequest request, String descricao, Exception ex) {
        log.warn("{} [{}] em {} | detalhe: {}", descricao, ref, request.getRequestURI(), ex.getMessage());
    }

    private String mensagemParaStatus(HttpStatus status) {
        return switch (status) {
            case BAD_REQUEST -> "Os dados enviados sao invalidos. Confira e tente novamente.";
            case UNAUTHORIZED -> "Nao foi possivel autenticar. Verifique seus dados ou faca login novamente.";
            case FORBIDDEN -> "Voce nao tem permissao para realizar esta acao.";
            case NOT_FOUND -> "O recurso solicitado nao foi encontrado.";
            case CONFLICT -> "Este registro ja existe. Verifique os dados e tente novamente.";
            case SERVICE_UNAVAILABLE -> "O servico esta temporariamente indisponivel. Tente novamente em instantes.";
            default -> MENSAGEM_ERRO_INTERNO;
        };
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String error, String message,
                                           String path, Map<String, String> fields) {
        return build(status, error, message, path, fields, null);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String error, String message,
                                           String path, Map<String, String> fields, String ref) {
        String finalMessage = ref == null ? message : message + " (Ref: " + ref + ")";
        ApiError body = new ApiError(Instant.now(), status.value(), error, finalMessage, path, fields, ref);
        return ResponseEntity.status(status).body(body);
    }
}
