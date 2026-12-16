package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.TipoRelatorio;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Relatório de Acompanhamento Individualizado (RAI - Anexo V). Também comporta o
 * RAE (Relatório de Atendimento Educacional) através de {@link #tipoRelatorio}.
 */
@Document(collection = "rai")
public class Rai extends BaseEntity {

    @Field("aluno_id")
    private UUID alunoId;

    @Field("pei_id")
    private UUID peiId;

    @Field("acompanhamento_id")
    private UUID acompanhamentoId;

    @Field("tipo_relatorio")
    private TipoRelatorio tipoRelatorio = TipoRelatorio.RAI;

    @Field("bimestre")
    private Integer bimestre;

    @Field("indicativo_regressao")
    private Boolean indicativoRegressao = false;

    @Field("descricao")
    private String descricao;

    @Field("periodo_letivo")
    private String periodoLetivo;

    @Field("componente_curricular")
    private String componenteCurricular;

    @Field("docente")
    private String docente;

    @Field("relacionamento_opcoes")
    private String relacionamentoOpcoes;

    @Field("relacionamento_outros")
    private String relacionamentoOutros;

    @Field("relacionamento_comentario")
    private String relacionamentoComentario;

    @Field("habilidades_cognitivas_opcoes")
    private String habilidadesCognitivasOpcoes;

    @Field("habilidades_cognitivas_outros")
    private String habilidadesCognitivasOutros;

    @Field("habilidades_cognitivas_comentario")
    private String habilidadesCognitivasComentario;

    @Field("habilidades_socioemocionais_opcoes")
    private String habilidadesSocioemocionaisOpcoes;

    @Field("habilidades_socioemocionais_outros")
    private String habilidadesSocioemocionaisOutros;

    @Field("habilidades_socioemocionais_comentario")
    private String habilidadesSocioemocionaisComentario;

    @Field("avancos_gerais")
    private String avancosGerais;

    @Field("dificuldades_aprendizagem")
    private String dificuldadesAprendizagem;

    @Field("fatores_externos")
    private String fatoresExternos;

    @Field("parecer")
    private String parecer;

    @Field("data_relatorio")
    private LocalDate dataRelatorio;

    @Field("assinatura_docente")
    private String assinaturaDocente;

    @Field("habilidades_desenvolvidas")
    private List<RaiHabilidade> habilidadesDesenvolvidas = new ArrayList<>();

    public Rai() {
    }

    public Rai(UUID alunoId, UUID peiId, UUID acompanhamentoId, TipoRelatorio tipoRelatorio,
               Integer bimestre, Boolean indicativoRegressao, String descricao) {
        this.alunoId = alunoId;
        this.peiId = peiId;
        this.acompanhamentoId = acompanhamentoId;
        this.tipoRelatorio = tipoRelatorio != null ? tipoRelatorio : TipoRelatorio.RAI;
        this.bimestre = bimestre;
        this.indicativoRegressao = indicativoRegressao != null ? indicativoRegressao : false;
        this.descricao = descricao;
    }

    public Rai(UUID id, UUID alunoId, UUID peiId, UUID acompanhamentoId, Integer bimestre,
               Boolean indicativoRegressao, String descricao, LocalDateTime criadoEm) {
        this(alunoId, peiId, acompanhamentoId, TipoRelatorio.RAI, bimestre, indicativoRegressao, descricao);
        setId(id);
        setCriadoEm(criadoEm);
    }

    public void substituirHabilidades(List<RaiHabilidade> novas) {
        this.habilidadesDesenvolvidas.clear();
        if (novas != null) {
            for (RaiHabilidade h : novas) {
                h.setRai(this);
                this.habilidadesDesenvolvidas.add(h);
            }
            this.habilidadesDesenvolvidas.sort(Comparator.comparingInt(
                    h -> h.getOrdem() != null ? h.getOrdem() : 0
            ));
        }
    }

    public void hidratarReferenciasInternas() {
        if (this.habilidadesDesenvolvidas != null) {
            for (RaiHabilidade h : this.habilidadesDesenvolvidas) {
                if (h != null) {
                    h.setRai(this);
                }
            }
            this.habilidadesDesenvolvidas.sort(Comparator.comparingInt(
                    h -> h.getOrdem() != null ? h.getOrdem() : 0
            ));
        }
    }

    public UUID getAlunoId() { return alunoId; }
    public void setAlunoId(UUID alunoId) { this.alunoId = alunoId; }

    public UUID getPeiId() { return peiId; }
    public void setPeiId(UUID peiId) { this.peiId = peiId; }

    public UUID getAcompanhamentoId() { return acompanhamentoId; }
    public void setAcompanhamentoId(UUID acompanhamentoId) { this.acompanhamentoId = acompanhamentoId; }

    public TipoRelatorio getTipoRelatorio() { return tipoRelatorio; }
    public void setTipoRelatorio(TipoRelatorio tipoRelatorio) {
        this.tipoRelatorio = tipoRelatorio != null ? tipoRelatorio : TipoRelatorio.RAI;
    }

    public Integer getBimestre() { return bimestre; }
    public void setBimestre(Integer bimestre) { this.bimestre = bimestre; }

    public Boolean getIndicativoRegressao() { return indicativoRegressao; }
    public void setIndicativoRegressao(Boolean indicativoRegressao) {
        this.indicativoRegressao = indicativoRegressao != null ? indicativoRegressao : false;
    }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public String getPeriodoLetivo() { return periodoLetivo; }
    public void setPeriodoLetivo(String periodoLetivo) { this.periodoLetivo = periodoLetivo; }

    public String getComponenteCurricular() { return componenteCurricular; }
    public void setComponenteCurricular(String componenteCurricular) { this.componenteCurricular = componenteCurricular; }

    public String getDocente() { return docente; }
    public void setDocente(String docente) { this.docente = docente; }

    public String getRelacionamentoOpcoes() { return relacionamentoOpcoes; }
    public void setRelacionamentoOpcoes(String relacionamentoOpcoes) { this.relacionamentoOpcoes = relacionamentoOpcoes; }

    public String getRelacionamentoOutros() { return relacionamentoOutros; }
    public void setRelacionamentoOutros(String relacionamentoOutros) { this.relacionamentoOutros = relacionamentoOutros; }

    public String getRelacionamentoComentario() { return relacionamentoComentario; }
    public void setRelacionamentoComentario(String relacionamentoComentario) { this.relacionamentoComentario = relacionamentoComentario; }

    public String getHabilidadesCognitivasOpcoes() { return habilidadesCognitivasOpcoes; }
    public void setHabilidadesCognitivasOpcoes(String habilidadesCognitivasOpcoes) { this.habilidadesCognitivasOpcoes = habilidadesCognitivasOpcoes; }

    public String getHabilidadesCognitivasOutros() { return habilidadesCognitivasOutros; }
    public void setHabilidadesCognitivasOutros(String habilidadesCognitivasOutros) { this.habilidadesCognitivasOutros = habilidadesCognitivasOutros; }

    public String getHabilidadesCognitivasComentario() { return habilidadesCognitivasComentario; }
    public void setHabilidadesCognitivasComentario(String habilidadesCognitivasComentario) { this.habilidadesCognitivasComentario = habilidadesCognitivasComentario; }

    public String getHabilidadesSocioemocionaisOpcoes() { return habilidadesSocioemocionaisOpcoes; }
    public void setHabilidadesSocioemocionaisOpcoes(String habilidadesSocioemocionaisOpcoes) { this.habilidadesSocioemocionaisOpcoes = habilidadesSocioemocionaisOpcoes; }

    public String getHabilidadesSocioemocionaisOutros() { return habilidadesSocioemocionaisOutros; }
    public void setHabilidadesSocioemocionaisOutros(String habilidadesSocioemocionaisOutros) { this.habilidadesSocioemocionaisOutros = habilidadesSocioemocionaisOutros; }

    public String getHabilidadesSocioemocionaisComentario() { return habilidadesSocioemocionaisComentario; }
    public void setHabilidadesSocioemocionaisComentario(String habilidadesSocioemocionaisComentario) { this.habilidadesSocioemocionaisComentario = habilidadesSocioemocionaisComentario; }

    public String getAvancosGerais() { return avancosGerais; }
    public void setAvancosGerais(String avancosGerais) { this.avancosGerais = avancosGerais; }

    public String getDificuldadesAprendizagem() { return dificuldadesAprendizagem; }
    public void setDificuldadesAprendizagem(String dificuldadesAprendizagem) { this.dificuldadesAprendizagem = dificuldadesAprendizagem; }

    public String getFatoresExternos() { return fatoresExternos; }
    public void setFatoresExternos(String fatoresExternos) { this.fatoresExternos = fatoresExternos; }

    public String getParecer() { return parecer; }
    public void setParecer(String parecer) { this.parecer = parecer; }

    public LocalDate getDataRelatorio() { return dataRelatorio; }
    public void setDataRelatorio(LocalDate dataRelatorio) { this.dataRelatorio = dataRelatorio; }

    public String getAssinaturaDocente() { return assinaturaDocente; }
    public void setAssinaturaDocente(String assinaturaDocente) { this.assinaturaDocente = assinaturaDocente; }

    public List<RaiHabilidade> getHabilidadesDesenvolvidas() { return habilidadesDesenvolvidas; }
    public void setHabilidadesDesenvolvidas(List<RaiHabilidade> habilidadesDesenvolvidas) {
        this.habilidadesDesenvolvidas = habilidadesDesenvolvidas != null ? habilidadesDesenvolvidas : new ArrayList<>();
    }
}
