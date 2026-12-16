package com.br.CLAI.domain;

import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;

/**
 * Subdocumento embutido em {@link AtaReuniao#getAssinaturas()} (TA8.1).
 */
public class AtaAssinatura extends BaseEntity {

    @Transient
    private AtaReuniao ata;

    @Field("nome_participante")
    private String nomeParticipante;

    @Field("papel_participante")
    private String papelParticipante;

    @DocumentReference
    @Field("usuario_id")
    private Usuario usuario;

    @Field("assinado_em")
    private LocalDateTime assinadoEm;

    @Field("ip_origem")
    private String ipOrigem;

    @Field("hash_conteudo")
    private String hashConteudo;

    public AtaAssinatura() {
    }

    public AtaAssinatura(AtaReuniao ata,
                         String nomeParticipante,
                         String papelParticipante,
                         Usuario usuario,
                         LocalDateTime assinadoEm,
                         String ipOrigem,
                         String hashConteudo) {
        this.ata = ata;
        this.nomeParticipante = nomeParticipante;
        this.papelParticipante = papelParticipante;
        this.usuario = usuario;
        this.assinadoEm = assinadoEm;
        this.ipOrigem = ipOrigem;
        this.hashConteudo = hashConteudo;
    }

    public AtaReuniao getAta() { return ata; }
    public void setAta(AtaReuniao ata) { this.ata = ata; }

    public String getNomeParticipante() { return nomeParticipante; }
    public void setNomeParticipante(String nomeParticipante) { this.nomeParticipante = nomeParticipante; }

    public String getPapelParticipante() { return papelParticipante; }
    public void setPapelParticipante(String papelParticipante) { this.papelParticipante = papelParticipante; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public LocalDateTime getAssinadoEm() { return assinadoEm; }
    public void setAssinadoEm(LocalDateTime assinadoEm) { this.assinadoEm = assinadoEm; }

    public String getIpOrigem() { return ipOrigem; }
    public void setIpOrigem(String ipOrigem) { this.ipOrigem = ipOrigem; }

    public String getHashConteudo() { return hashConteudo; }
    public void setHashConteudo(String hashConteudo) { this.hashConteudo = hashConteudo; }
}
