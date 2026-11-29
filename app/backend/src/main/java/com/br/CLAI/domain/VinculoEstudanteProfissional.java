package com.br.CLAI.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Vínculo de responsabilidade entre um profissional ({@link Usuario}) e um estudante ({@link Aluno}),
 * com referência opcional ao cargo de atuação ({@link Cargo}).
 * Gerenciado exclusivamente pela Coordenação da CLAI.
 */
@Entity
@Table(name = "vinculo_estudante_profissional", schema = "sigi")
public class VinculoEstudanteProfissional extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(optional = false)
    @JoinColumn(name = "aluno_id", nullable = false)
    private Aluno aluno;

    @ManyToOne
    @JoinColumn(name = "cargo_id")
    private Cargo cargo;

    @Column(name = "observacao", columnDefinition = "TEXT")
    private String observacao;

    public VinculoEstudanteProfissional() {
    }

    public VinculoEstudanteProfissional(Usuario usuario, Aluno aluno, Cargo cargo, String observacao) {
        this.usuario = usuario;
        this.aluno = aluno;
        this.cargo = cargo;
        this.observacao = observacao;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Aluno getAluno() {
        return aluno;
    }

    public void setAluno(Aluno aluno) {
        this.aluno = aluno;
    }

    public Cargo getCargo() {
        return cargo;
    }

    public void setCargo(Cargo cargo) {
        this.cargo = cargo;
    }

    public String getObservacao() {
        return observacao;
    }

    public void setObservacao(String observacao) {
        this.observacao = observacao;
    }
}
