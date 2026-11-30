package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.StatusEstudoCaso;
import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "estudo_de_caso", schema = "sigi")
@BatchSize(size = 50)
public class EstudoDeCaso extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "aluno_id", nullable = false)
    private Aluno aluno;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusEstudoCaso status = StatusEstudoCaso.ATIVO;

    @Column(name = "diagnostico_inicial", columnDefinition = "TEXT")
    private String diagnosticoInicial;

    @Column(name = "historico", columnDefinition = "TEXT")
    private String historico;

    @Column(name = "historico_familiar", columnDefinition = "TEXT")
    private String historicoFamiliar;

    @Column(name = "historico_socioemocional", columnDefinition = "TEXT")
    private String historicoSocioemocional;

    @Column(name = "versao", nullable = false)
    private Integer versao = 1;

    @ManyToOne
    @JoinColumn(name = "estudo_origem_id")
    private EstudoDeCaso estudoOrigem;

    @ManyToMany
    @JoinTable(
            name = "estudo_caso_indicador",
            schema = "sigi",
            joinColumns = @JoinColumn(name = "estudo_de_caso_id"),
            inverseJoinColumns = @JoinColumn(name = "indicador_id")
    )
    @BatchSize(size = 50)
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
        this.indicadores = indicadores;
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
