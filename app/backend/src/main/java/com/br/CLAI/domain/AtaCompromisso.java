package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.StatusCompromisso;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Subdocumento embutido em {@link AtaReuniao#getCompromissos()} (TA8.3).
 */
public class AtaCompromisso extends BaseEntity {

    @Transient
    private AtaReuniao ata;

    @Field("descricao")
    private String descricao;

    @DocumentReference
    @Field("responsavel_id")
    private Usuario responsavel;

    @Field("prazo")
    private LocalDate prazo;

    @Field("status")
    private StatusCompromisso status = StatusCompromisso.PENDENTE;

    @Field("lembrete_enviado_em")
    private LocalDateTime lembreteEnviadoEm;

    public AtaCompromisso() {
    }

    public AtaCompromisso(AtaReuniao ata,
                          String descricao,
                          Usuario responsavel,
                          LocalDate prazo) {
        this.ata = ata;
        this.descricao = descricao;
        this.responsavel = responsavel;
        this.prazo = prazo;
        this.status = StatusCompromisso.PENDENTE;
    }

    public AtaReuniao getAta() { return ata; }
    public void setAta(AtaReuniao ata) { this.ata = ata; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public Usuario getResponsavel() { return responsavel; }
    public void setResponsavel(Usuario responsavel) { this.responsavel = responsavel; }

    public LocalDate getPrazo() { return prazo; }
    public void setPrazo(LocalDate prazo) { this.prazo = prazo; }

    public StatusCompromisso getStatus() { return status; }
    public void setStatus(StatusCompromisso status) { this.status = status; }

    public LocalDateTime getLembreteEnviadoEm() { return lembreteEnviadoEm; }
    public void setLembreteEnviadoEm(LocalDateTime lembreteEnviadoEm) { this.lembreteEnviadoEm = lembreteEnviadoEm; }
}
