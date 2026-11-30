package com.br.CLAI.handler;

import com.br.CLAI.exception.AcessoNegadoException;
import com.br.CLAI.exception.ArmazenamentoException;
import com.br.CLAI.exception.AtaFinalizadaException;
import com.br.CLAI.exception.ConflitoException;
import com.br.CLAI.exception.IaIndisponivelException;
import com.br.CLAI.exception.IaTimeoutException;
import com.br.CLAI.exception.MuitasTentativasLoginException;
import com.br.CLAI.exception.NaoEncontradoException;
import com.br.CLAI.exception.RegraDeNegocioException;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NaoEncontradoException.class)
    public ProblemDetail handleNaoEncontradoException(NaoEncontradoException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problemDetail.setTitle("Recurso Não Encontrado");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/nao-encontrado"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler({AcessoNegadoException.class, AccessDeniedException.class})
    public ProblemDetail handleAcessoNegadoException(RuntimeException ex) {
        if (ex instanceof AccessDeniedException && !(ex instanceof AcessoNegadoException)) {
            var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()
                    || auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) {
                return handleAutenticacaoAusenteException(
                        new AuthenticationCredentialsNotFoundException("Autenticação obrigatória para acessar este recurso.")
                );
            }
        }

        String detail = ex.getMessage();
        if (detail == null || detail.isBlank() || "Access Denied".equalsIgnoreCase(detail.trim())) {
            detail = "Seu perfil não possui permissão para acessar este recurso.";
        }

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, detail);
        problemDetail.setTitle("Acesso Negado");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/acesso-negado"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler({DisabledException.class, LockedException.class})
    public ProblemDetail handleContaRevogadaException(AuthenticationException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                "Acesso revogado: o vínculo deste usuário encontra-se desativado."
        );
        problemDetail.setTitle("Sessão Revogada");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/sessao-revogada"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler({AuthenticationCredentialsNotFoundException.class, InsufficientAuthenticationException.class})
    public ProblemDetail handleAutenticacaoAusenteException(AuthenticationException ex) {
        String detail = (ex.getMessage() != null && !ex.getMessage().isBlank())
                ? ex.getMessage()
                : "Autenticação obrigatória para acessar este recurso.";

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, detail);
        problemDetail.setTitle("Não Autorizado");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/nao-autorizado"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthenticationException(AuthenticationException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                "Credenciais inválidas: username ou senha incorretos."
        );
        problemDetail.setTitle("Falha na Autenticação");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/falha-autenticacao"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler(MuitasTentativasLoginException.class)
    public ResponseEntity<ProblemDetail> handleMuitasTentativasLoginException(MuitasTentativasLoginException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
        problemDetail.setTitle("Muitas Tentativas de Autenticação");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/muitas-tentativas-login"));
        problemDetail.setProperty("retryAfterSeconds", ex.getRetryAfterSeconds());
        problemDetail.setProperty("timestamp", Instant.now());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()))
                .body(problemDetail);
    }

    @ExceptionHandler(RegraDeNegocioException.class)
    public ProblemDetail handleRegraDeNegocioException(RegraDeNegocioException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problemDetail.setTitle("Erro de Regra de Negócio");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/regra-de-negocio"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler(ConflitoException.class)
    public ProblemDetail handleConflitoException(ConflitoException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problemDetail.setTitle("Conflito de Dados");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/conflito"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolationException(DataIntegrityViolationException ex) {
        log.warn("Violação de integridade referencial/unicidade no banco de dados: {}", ex.getMessage());
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "Operação não pôde ser concluída devido a conflito de integridade ou registro duplicado."
        );
        problemDetail.setTitle("Conflito de Integridade de Dados");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/integridade-dados"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONTENT_TOO_LARGE,
                "O arquivo enviado excede o tamanho máximo permitido (10 MB)."
        );
        problemDetail.setTitle("Arquivo Muito Grande");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/arquivo-muito-grande"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            ConstraintViolationException.class
    })
    public ProblemDetail handleRequisicaoMalformadaException(Exception ex) {
        String detail = switch (ex) {
            case MethodArgumentTypeMismatchException mismatch ->
                    "Parâmetro inválido '" + mismatch.getName() + "': formato ou tipo incompatível.";
            case MissingServletRequestParameterException missing ->
                    "Parâmetro obrigatório ausente: '" + missing.getParameterName() + "'.";
            case ConstraintViolationException violation ->
                    violation.getConstraintViolations().stream()
                            .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                            .collect(Collectors.joining(", "));
            default -> "O corpo da requisição está ausente, malformado ou contém valores inválidos.";
        };
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problemDetail.setTitle("Requisição Inválida");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/requisicao-invalida"));
        if (ex instanceof ConstraintViolationException violation) {
            Map<String, String> errors = new LinkedHashMap<>();
            violation.getConstraintViolations().forEach(v ->
                    errors.putIfAbsent(v.getPropertyPath().toString(), v.getMessage())
            );
            problemDetail.setProperty("errors", errors);
        }
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler(IaTimeoutException.class)
    public ProblemDetail handleIaTimeoutException(IaTimeoutException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.GATEWAY_TIMEOUT, ex.getMessage());
        problemDetail.setTitle("Tempo Limite Excedido na Adaptação via IA");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/ia-timeout"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler(IaIndisponivelException.class)
    public ProblemDetail handleIaIndisponivelException(IaIndisponivelException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
        problemDetail.setTitle("Serviço de Adaptação via IA Indisponível");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/ia-indisponivel"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler(AtaFinalizadaException.class)
    public ProblemDetail handleAtaFinalizadaException(AtaFinalizadaException ex) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problemDetail.setTitle("Ata Finalizada – Imutável");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/ata-finalizada"));
        if (ex.getAtaId() != null) {
            problemDetail.setProperty("termoAditivoUri", "/api/atas/" + ex.getAtaId() + "/termos-aditivos");
        }
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error -> {
            String msg = error.getDefaultMessage() != null ? error.getDefaultMessage() : "Valor inválido";
            errors.putIfAbsent(error.getField(), msg);
        });

        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problemDetail.setTitle("Erro de Validação de Campos");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/validacao"));
        problemDetail.setProperty("errors", errors);
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler(ArmazenamentoException.class)
    public ProblemDetail handleArmazenamentoException(ArmazenamentoException ex) {
        log.error("Erro de armazenamento de arquivo: {}", ex.getMessage(), ex);
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Falha interna ao processar o armazenamento seguro do documento."
        );
        problemDetail.setTitle("Erro Interno de Armazenamento");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/erro-armazenamento"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler(SecurityException.class)
    public ProblemDetail handleSecurityException(SecurityException ex) {
        log.error("Violação de segurança em operação interna: {}", ex.getMessage(), ex);
        boolean pathTraversal = ex.getMessage() != null && ex.getMessage().contains("Path Traversal");
        HttpStatus status = pathTraversal ? HttpStatus.FORBIDDEN : HttpStatus.INTERNAL_SERVER_ERROR;
        String detail = pathTraversal
                ? "Operação bloqueada por violação de segurança de caminho de arquivo."
                : "Falha interna de segurança ao processar o documento protegido.";

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, detail);
        problemDetail.setTitle(pathTraversal ? "Acesso Negado" : "Erro Interno de Segurança");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/violacao-seguranca"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGenericException(Exception ex) {
        if (ex instanceof ErrorResponse errorResponse) {
            ProblemDetail body = errorResponse.getBody();
            ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                    errorResponse.getStatusCode(),
                    body.getDetail() != null ? body.getDetail() : ex.getMessage()
            );
            pd.setTitle(body.getTitle() != null ? body.getTitle() : "Erro na Requisição HTTP");
            pd.setType(URI.create("https://api.sigi.com/errors/http-" + errorResponse.getStatusCode().value()));
            pd.setProperty("timestamp", Instant.now());
            return pd;
        }

        log.error("Erro inesperado não tratado na API: {}", ex.getMessage(), ex);
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro interno inesperado. Tente novamente mais tarde."
        );
        problemDetail.setTitle("Erro Interno do Servidor");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/erro-interno"));
        problemDetail.setProperty("timestamp", Instant.now());
        return problemDetail;
    }
}
