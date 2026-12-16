package com.br.CLAI.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Registro imutável de trilha de auditoria (US 06 - TA6.1 / TA6.3).
 * <p>
 * Intencionalmente NÃO estende {@link BaseEntity} e NÃO utiliza soft delete,
 * garantindo natureza append-only sem deleção lógica ou física.
 */
@Document(collection = "audit_log")
public class AuditLog {

    @Id
    private UUID id;

    @Field("usuario_id")
    private UUID usuarioId;

    @Field("acao")
    private String acao;

    @Field("entidade")
    private String entidade;

    @Field("entidade_id")
    private UUID entidadeId;

    @Field("aluno_id")
    private UUID alunoId;

    @Field("endpoint")
    private String endpoint;

    @Field("metodo_http")
    private String metodoHttp;

    @Field("detalhes")
    private String detalhes;

    @Field("timestamp")
    private LocalDateTime timestamp;

    protected AuditLog() {
    }

    public AuditLog(
            UUID usuarioId,
            String acao,
            String entidade,
            UUID entidadeId,
            String endpoint,
            String metodoHttp,
            String detalhes,
            LocalDateTime timestamp
    ) {
        this(usuarioId, acao, entidade, entidadeId, null, endpoint, metodoHttp, detalhes, timestamp);
    }

    public AuditLog(
            UUID usuarioId,
            String acao,
            String entidade,
            UUID entidadeId,
            UUID alunoId,
            String endpoint,
            String metodoHttp,
            String detalhes,
            LocalDateTime timestamp
    ) {
        this.usuarioId = usuarioId;
        this.acao = acao;
        this.entidade = entidade;
        this.entidadeId = entidadeId;
        this.alunoId = alunoId;
        this.endpoint = endpoint;
        this.metodoHttp = metodoHttp;
        this.detalhes = detalhes;
        this.timestamp = timestamp != null ? timestamp : LocalDateTime.now();
    }

    public void impedirAtualizacao() {
        throw new UnsupportedOperationException(
                "Registros da coleção audit_log são estritamente imutáveis e não permitem alteração (TA6.3)."
        );
    }

    public void impedirExclusao() {
        throw new UnsupportedOperationException(
                "Registros da coleção audit_log são estritamente imutáveis e não permitem deleção (TA6.3)."
        );
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getUsuarioId() {
        return usuarioId;
    }

    public String getAcao() {
        return acao;
    }

    public String getEntidade() {
        return entidade;
    }

    public UUID getEntidadeId() {
        return entidadeId;
    }

    public UUID getAlunoId() {
        return alunoId;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public String getMetodoHttp() {
        return metodoHttp;
    }

    public String getDetalhes() {
        return detalhes;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
