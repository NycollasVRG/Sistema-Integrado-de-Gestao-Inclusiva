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
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.MismatchedInputException;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final Map<String, String> ROTULOS_CAMPOS = Map.ofEntries(
            Map.entry("nomeCompleto", "Nome completo"),
            Map.entry("nome", "Nome"),
            Map.entry("matricula", "Matrícula"),
            Map.entry("cpf", "CPF"),
            Map.entry("curso", "Curso"),
            Map.entry("turma", "Turma"),
            Map.entry("status", "Situação"),
            Map.entry("fotoUrl", "URL da foto"),
            Map.entry("tagsDificuldadeIds", "Tags de deficiência"),
            Map.entry("periodoLetivo", "Período letivo"),
            Map.entry("periodoIngresso", "Período de ingresso"),
            Map.entry("semestreAno", "Semestre/Ano"),
            Map.entry("dataNascimento", "Data de nascimento"),
            Map.entry("telefoneEstudante", "Telefone do estudante"),
            Map.entry("emailEstudante", "E-mail do estudante"),
            Map.entry("nomeResponsavel", "Nome do responsável"),
            Map.entry("grauParentescoResponsavel", "Grau de parentesco"),
            Map.entry("telefoneResponsavel", "Telefone do responsável"),
            Map.entry("emailResponsavel", "E-mail do responsável"),
            Map.entry("dataAssinatura", "Data de assinatura"),
            Map.entry("dataRelatorio", "Data do relatório"),
            Map.entry("dataAtendimento", "Data do atendimento"),
            Map.entry("tipoAtendimento", "Natureza do atendimento"),
            Map.entry("profissionalResponsavel", "Profissional responsável"),
            Map.entry("descricao", "Descrição"),
            Map.entry("dataReuniao", "Data e hora da reunião"),
            Map.entry("tipoReuniao", "Tipo de reunião"),
            Map.entry("localReuniao", "Local da reunião"),
            Map.entry("pauta", "Pauta"),
            Map.entry("prazo", "Prazo"),
            Map.entry("componenteCurricular", "Componente curricular"),
            Map.entry("docente", "Docente"),
            Map.entry("bimestre", "Bimestre"),
            Map.entry("parecer", "Parecer"),
            Map.entry("objetivoGeral", "Objetivo geral"),
            Map.entry("metodologia", "Metodologia"),
            Map.entry("avaliacao", "Avaliação"),
            Map.entry("habilidadesInteresses", "Habilidades e interesses"),
            Map.entry("propostasAdaptacoes", "Propostas de adaptações"),
            Map.entry("senha", "Senha"),
            Map.entry("role", "Perfil de acesso"),
            Map.entry("nivelRestricao", "Nível de restrição"),
            Map.entry("codigo", "Código"),
            Map.entry("usuarioId", "ID do usuário"),
            Map.entry("alunoId", "ID do estudante"),
            Map.entry("acompanhamentoId", "ID do acompanhamento"),
            Map.entry("disciplinaId", "ID da disciplina")
    );

    private static String rotuloCampo(String campo) {
        if (campo == null || campo.isBlank()) {
            return "Campo";
        }
        String direto = ROTULOS_CAMPOS.get(campo);
        if (direto != null) {
            return direto;
        }
        int ultimoPonto = campo.lastIndexOf('.');
        if (ultimoPonto >= 0 && ultimoPonto < campo.length() - 1) {
            String folha = campo.substring(ultimoPonto + 1);
            String rotuloFolha = ROTULOS_CAMPOS.get(folha);
            if (rotuloFolha != null) {
                return rotuloFolha;
            }
        }
        return campo;
    }

    private static String extrairCaminhoCampo(MismatchedInputException ex) {
        if (ex.getPath() == null || ex.getPath().isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (var ref : ex.getPath()) {
            if (ref.getPropertyName() != null) {
                if (!sb.isEmpty()) {
                    sb.append('.');
                }
                sb.append(ref.getPropertyName());
            } else if (ref.getIndex() >= 0) {
                sb.append('[').append(ref.getIndex()).append(']');
            }
        }
        return sb.isEmpty() ? null : sb.toString();
    }

    private static String mensagemParaTipoInvalido(Class<?> tipoAlvo) {
        if (tipoAlvo == null) {
            return "Formato ou valor inválido.";
        }
        if (LocalDate.class.isAssignableFrom(tipoAlvo)) {
            return "Formato de data inválido. Informe uma data válida (dd/mm/aaaa).";
        }
        if (LocalDateTime.class.isAssignableFrom(tipoAlvo)) {
            return "Formato de data e hora inválido. Informe uma data e hora válidas (dd/mm/aaaa hh:mm).";
        }
        if (UUID.class.isAssignableFrom(tipoAlvo)) {
            return "Identificador mal formatado.";
        }
        if (tipoAlvo.isEnum()) {
            return "Valor selecionado inválido.";
        }
        if (Number.class.isAssignableFrom(tipoAlvo) || tipoAlvo.isPrimitive()) {
            return "Valor numérico ou booleano inválido.";
        }
        return "Formato ou tipo incompatível.";
    }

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
        Map<String, String> errors = new LinkedHashMap<>();
        String detail;

        if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            String rotulo = rotuloCampo(mismatch.getName());
            String motivo = mensagemParaTipoInvalido(mismatch.getRequiredType());
            detail = rotulo + ": " + motivo;
            if (mismatch.getName() != null) {
                errors.put(mismatch.getName(), motivo);
            }
        } else if (ex instanceof MissingServletRequestParameterException missing) {
            String rotulo = rotuloCampo(missing.getParameterName());
            detail = "Parâmetro obrigatório ausente: '" + rotulo + "'.";
            errors.put(missing.getParameterName(), "Campo obrigatório.");
        } else if (ex instanceof ConstraintViolationException violation) {
            violation.getConstraintViolations().forEach(v ->
                    errors.putIfAbsent(v.getPropertyPath().toString(), v.getMessage())
            );
            detail = violation.getConstraintViolations().stream()
                    .map(v -> rotuloCampo(v.getPropertyPath().toString()) + ": " + v.getMessage())
                    .collect(Collectors.joining("; "));
        } else if (ex instanceof HttpMessageNotReadableException notReadable
                && notReadable.getCause() instanceof MismatchedInputException mismatched) {
            String campo = extrairCaminhoCampo(mismatched);
            Class<?> tipoAlvo = mismatched instanceof InvalidFormatException invalidFormat
                    ? invalidFormat.getTargetType()
                    : mismatched.getTargetType();
            String motivo = mensagemParaTipoInvalido(tipoAlvo);
            if (campo != null) {
                errors.put(campo, motivo);
                detail = rotuloCampo(campo) + ": " + motivo;
            } else {
                detail = "Os dados enviados contêm valores mal formatados. " + motivo;
            }
        } else {
            detail = "O corpo da requisição está ausente, malformado ou contém valores inválidos.";
        }

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problemDetail.setTitle("Requisição Inválida");
        problemDetail.setType(URI.create("https://api.sigi.com/errors/requisicao-invalida"));
        if (!errors.isEmpty()) {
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

        String detail = errors.entrySet().stream()
                .map(entry -> rotuloCampo(entry.getKey()) + ": " + entry.getValue())
                .collect(Collectors.joining("; "));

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
