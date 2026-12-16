package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.StatusAta;
import com.br.CLAI.domain.enums.TipoReuniao;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Ata de reunião pedagógica ou de alinhamento com famílias vinculada ao prontuário do estudante (US 08).
 * Embute os subdocumentos {@link AtaAssinatura}, {@link AtaCompromisso} e {@link AtaTermoAditivo}.
 */
@Document(collection = "ata_reuniao")
public class AtaReuniao extends BaseEntity {

    @DocumentReference
    @Field("aluno_id")
    private Aluno aluno;

    @Field("tipo_reuniao")
    private TipoReuniao tipoReuniao;

    @Field("data_reuniao")
    private LocalDateTime dataReuniao;

    @Field("local_reuniao")
    private String localReuniao;

    @Field("pauta")
    private String pauta;

    @Field("deliberacoes")
    private String deliberacoes;

    @Field("status")
    private StatusAta status = StatusAta.RASCUNHO;

    @Field("documento_nome_original")
    private String documentoNomeOriginal;

    @Field("documento_content_type")
    private String documentoContentType;

    @Field("documento_tamanho_bytes")
    private Long documentoTamanhoBytes;

    @Field("documento_caminho")
    private String documentoCaminho;

    @Field("documento_iv")
    private String documentoIv;

    @Field("finalizada_em")
    private LocalDateTime finalizadaEm;

    @Field("finalizada_por")
    private UUID finalizadaPor;

    @Field("assinaturas")
    private List<AtaAssinatura> assinaturas = new ArrayList<>();

    @Field("compromissos")
    private List<AtaCompromisso> compromissos = new ArrayList<>();

    @Field("termos_aditivos")
    private List<AtaTermoAditivo> termosAditivos = new ArrayList<>();

    public AtaReuniao() {
    }

    public AtaReuniao(Aluno aluno,
                      TipoReuniao tipoReuniao,
                      LocalDateTime dataReuniao,
                      String localReuniao,
                      String pauta,
                      String deliberacoes) {
        this.aluno = aluno;
        this.tipoReuniao = tipoReuniao;
        this.dataReuniao = dataReuniao;
        this.localReuniao = localReuniao;
        this.pauta = pauta;
        this.deliberacoes = deliberacoes;
        this.status = StatusAta.RASCUNHO;
    }

    public boolean possuiDocumentoAssinado() {
        return documentoCaminho != null && !documentoCaminho.isBlank()
                && documentoIv != null && !documentoIv.isBlank();
    }

    public boolean isFinalizada() {
        return status == StatusAta.FINALIZADA;
    }

    public void adicionarAssinatura(AtaAssinatura assinatura) {
        if (assinatura.getId() == null) {
            assinatura.setId(UUID.randomUUID());
        }
        assinatura.setAta(this);
        this.assinaturas.add(assinatura);
    }

    public void adicionarCompromisso(AtaCompromisso compromisso) {
        if (compromisso.getId() == null) {
            compromisso.setId(UUID.randomUUID());
        }
        compromisso.setAta(this);
        this.compromissos.add(compromisso);
    }

    public void adicionarTermoAditivo(AtaTermoAditivo termoAditivo) {
        if (termoAditivo.getId() == null) {
            termoAditivo.setId(UUID.randomUUID());
        }
        termoAditivo.setAta(this);
        this.termosAditivos.add(termoAditivo);
    }

    public void hidratarReferenciasInternas() {
        if (this.assinaturas != null) {
            for (AtaAssinatura a : this.assinaturas) {
                if (a != null) a.setAta(this);
            }
        }
        if (this.compromissos != null) {
            for (AtaCompromisso c : this.compromissos) {
                if (c != null) c.setAta(this);
            }
        }
        if (this.termosAditivos != null) {
            for (AtaTermoAditivo t : this.termosAditivos) {
                if (t != null) t.setAta(this);
            }
        }
    }

    public Aluno getAluno() { return aluno; }
    public void setAluno(Aluno aluno) { this.aluno = aluno; }

    public TipoReuniao getTipoReuniao() { return tipoReuniao; }
    public void setTipoReuniao(TipoReuniao tipoReuniao) { this.tipoReuniao = tipoReuniao; }

    public LocalDateTime getDataReuniao() { return dataReuniao; }
    public void setDataReuniao(LocalDateTime dataReuniao) { this.dataReuniao = dataReuniao; }

    public String getLocalReuniao() { return localReuniao; }
    public void setLocalReuniao(String localReuniao) { this.localReuniao = localReuniao; }

    public String getPauta() { return pauta; }
    public void setPauta(String pauta) { this.pauta = pauta; }

    public String getDeliberacoes() { return deliberacoes; }
    public void setDeliberacoes(String deliberacoes) { this.deliberacoes = deliberacoes; }

    public StatusAta getStatus() { return status; }
    public void setStatus(StatusAta status) { this.status = status; }

    public String getDocumentoNomeOriginal() { return documentoNomeOriginal; }
    public void setDocumentoNomeOriginal(String documentoNomeOriginal) { this.documentoNomeOriginal = documentoNomeOriginal; }

    public String getDocumentoContentType() { return documentoContentType; }
    public void setDocumentoContentType(String documentoContentType) { this.documentoContentType = documentoContentType; }

    public Long getDocumentoTamanhoBytes() { return documentoTamanhoBytes; }
    public void setDocumentoTamanhoBytes(Long documentoTamanhoBytes) { this.documentoTamanhoBytes = documentoTamanhoBytes; }

    public String getDocumentoCaminho() { return documentoCaminho; }
    public void setDocumentoCaminho(String documentoCaminho) { this.documentoCaminho = documentoCaminho; }

    public String getDocumentoIv() { return documentoIv; }
    public void setDocumentoIv(String documentoIv) { this.documentoIv = documentoIv; }

    public LocalDateTime getFinalizadaEm() { return finalizadaEm; }
    public void setFinalizadaEm(LocalDateTime finalizadaEm) { this.finalizadaEm = finalizadaEm; }

    public UUID getFinalizadaPor() { return finalizadaPor; }
    public void setFinalizadaPor(UUID finalizadaPor) { this.finalizadaPor = finalizadaPor; }

    public List<AtaAssinatura> getAssinaturas() { return assinaturas; }
    public void setAssinaturas(List<AtaAssinatura> assinaturas) {
        this.assinaturas = assinaturas != null ? assinaturas : new ArrayList<>();
    }

    public List<AtaCompromisso> getCompromissos() { return compromissos; }
    public void setCompromissos(List<AtaCompromisso> compromissos) {
        this.compromissos = compromissos != null ? compromissos : new ArrayList<>();
    }

    public List<AtaTermoAditivo> getTermosAditivos() { return termosAditivos; }
    public void setTermosAditivos(List<AtaTermoAditivo> termosAditivos) {
        this.termosAditivos = termosAditivos != null ? termosAditivos : new ArrayList<>();
    }
}
