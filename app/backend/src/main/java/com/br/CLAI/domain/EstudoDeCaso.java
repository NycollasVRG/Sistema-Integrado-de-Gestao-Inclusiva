package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.StatusEstudoCaso;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.ArrayList;
import java.util.List;

@Document(collection = "estudo_de_caso")
public class EstudoDeCaso extends BaseEntity {

    @DocumentReference
    @Field("aluno_id")
    private Aluno aluno;

    @Field("status")
    private StatusEstudoCaso status = StatusEstudoCaso.ATIVO;

    @Field("diagnostico_inicial")
    private String diagnosticoInicial;

    @Field("historico")
    private String historico;

    @Field("historico_familiar")
    private String historicoFamiliar;

    @Field("historico_socioemocional")
    private String historicoSocioemocional;

    @Field("versao")
    private Integer versao = 1;

    @DocumentReference
    @Field("estudo_origem_id")
    private EstudoDeCaso estudoOrigem;

    @DocumentReference
    @Field("indicadores_ids")
    private List<IndicadorReutilizavel> indicadores = new ArrayList<>();

    public EstudoDeCaso() {
    }

    public EstudoDeCaso(Aluno aluno, StatusEstudoCaso status, String diagnosticoInicial) {
        this.aluno = aluno;
        this.status = status;
        this.diagnosticoInicial = diagnosticoInicial;
        this.versao = 1;
    }

    public Aluno getAluno() {
        return aluno;
    }

    public void setAluno(Aluno aluno) {
        this.aluno = aluno;
    }

    public StatusEstudoCaso getStatus() {
        return status;
    }

    public void setStatus(StatusEstudoCaso status) {
        this.status = status;
    }

    public String getDiagnosticoInicial() {
        return diagnosticoInicial;
    }

    public void setDiagnosticoInicial(String diagnosticoInicial) {
        this.diagnosticoInicial = diagnosticoInicial;
    }

    public String getHistorico() {
        return historico;
    }

    public void setHistorico(String historico) {
        this.historico = historico;
    }

    public List<IndicadorReutilizavel> getIndicadores() {
        return indicadores;
    }

    public void setIndicadores(List<IndicadorReutilizavel> indicadores) {
        this.indicadores = indicadores != null ? indicadores : new ArrayList<>();
    }

    public String getHistoricoFamiliar() {
        return historicoFamiliar;
    }

    public void setHistoricoFamiliar(String historicoFamiliar) {
        this.historicoFamiliar = historicoFamiliar;
    }

    public String getHistoricoSocioemocional() {
        return historicoSocioemocional;
    }

    public void setHistoricoSocioemocional(String historicoSocioemocional) {
        this.historicoSocioemocional = historicoSocioemocional;
    }

    public Integer getVersao() {
        return versao;
    }

    public void setVersao(Integer versao) {
        this.versao = versao;
    }

    public EstudoDeCaso getEstudoOrigem() {
        return estudoOrigem;
    }

    public void setEstudoOrigem(EstudoDeCaso estudoOrigem) {
        this.estudoOrigem = estudoOrigem;
    }
}
