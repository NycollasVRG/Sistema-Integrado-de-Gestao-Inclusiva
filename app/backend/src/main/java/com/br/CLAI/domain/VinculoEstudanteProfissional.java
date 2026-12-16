package com.br.CLAI.domain;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Vínculo de responsabilidade entre um profissional ({@link Usuario}) e um estudante ({@link Aluno}),
 * com referência opcional ao cargo de atuação ({@link Cargo}).
 * Gerenciado exclusivamente pela Coordenação da CLAI.
 */
@Document(collection = "vinculo_estudante_profissional")
public class VinculoEstudanteProfissional extends BaseEntity {

    @DocumentReference
    @Field("usuario_id")
    private Usuario usuario;

    @DocumentReference
    @Field("aluno_id")
    private Aluno aluno;

    @DocumentReference
    @Field("cargo_id")
    private Cargo cargo;

    @Field("observacao")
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
