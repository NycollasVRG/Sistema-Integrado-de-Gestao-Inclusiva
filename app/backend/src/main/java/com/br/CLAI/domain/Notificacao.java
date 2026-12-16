package com.br.CLAI.domain;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Notificação destinada a um perfil do sistema. Infraestrutura compartilhada
 * pelas US 01, US 03 (TA3.3), US 08 e US 10.
 */
@Document(collection = "notificacao")
public class Notificacao extends BaseEntity {

    @Field("perfil_destinatario")
    private String perfilDestinatario;

    @Field("usuario_destinatario_id")
    private UUID usuarioDestinatarioId;

    @Field("aluno_id")
    private UUID alunoId;

    @Field("titulo")
    private String titulo;

    @Field("mensagem")
    private String mensagem;

    @Field("link_referencia")
    private String linkReferencia;

    @Field("lida")
    private Boolean lida = false;

    public Notificacao() {
    }

    public Notificacao(String perfilDestinatario, String titulo, String mensagem, String linkReferencia) {
        this(perfilDestinatario, null, titulo, mensagem, linkReferencia);
    }

    public Notificacao(String perfilDestinatario, UUID usuarioDestinatarioId, String titulo,
                       String mensagem, String linkReferencia) {
        this(perfilDestinatario, usuarioDestinatarioId, null, titulo, mensagem, linkReferencia);
    }

    public Notificacao(String perfilDestinatario, UUID usuarioDestinatarioId, UUID alunoId, String titulo,
                       String mensagem, String linkReferencia) {
        this.perfilDestinatario = perfilDestinatario;
        this.usuarioDestinatarioId = usuarioDestinatarioId;
        this.alunoId = alunoId;
        this.titulo = titulo;
        this.mensagem = mensagem;
        this.linkReferencia = linkReferencia;
        this.lida = false;
    }

    public Notificacao(UUID id, String perfilDestinatario, String titulo, String mensagem,
                       String linkReferencia, Boolean lida, LocalDateTime criadoEm) {
        this(perfilDestinatario, null, titulo, mensagem, linkReferencia);
        setId(id);
        setLida(lida != null ? lida : false);
        setCriadoEm(criadoEm);
    }

    public String getPerfilDestinatario() {
        return perfilDestinatario;
    }

    public void setPerfilDestinatario(String perfilDestinatario) {
        this.perfilDestinatario = perfilDestinatario;
    }

    public UUID getUsuarioDestinatarioId() {
        return usuarioDestinatarioId;
    }

    public void setUsuarioDestinatarioId(UUID usuarioDestinatarioId) {
        this.usuarioDestinatarioId = usuarioDestinatarioId;
    }

    public UUID getAlunoId() {
        return alunoId;
    }

    public void setAlunoId(UUID alunoId) {
        this.alunoId = alunoId;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getMensagem() {
        return mensagem;
    }

    public void setMensagem(String mensagem) {
        this.mensagem = mensagem;
    }

    public String getLinkReferencia() {
        return linkReferencia;
    }

    public void setLinkReferencia(String linkReferencia) {
        this.linkReferencia = linkReferencia;
    }

    public Boolean getLida() {
        return lida;
    }

    public void setLida(Boolean lida) {
        this.lida = lida != null ? lida : false;
    }
}
