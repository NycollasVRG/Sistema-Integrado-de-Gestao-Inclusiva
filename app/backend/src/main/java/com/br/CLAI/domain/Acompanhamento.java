package com.br.CLAI.domain;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;

@Document(collection = "acompanhamento")
public class Acompanhamento extends BaseEntity {

    @DocumentReference
    @Field("aluno_id")
    private Aluno aluno;

    @Field("data_inicio")
    private LocalDate dataInicio = LocalDate.now();

    public Acompanhamento() {
    }

    public Acompanhamento(Aluno aluno, LocalDate dataInicio) {
        this.aluno = aluno;
        this.dataInicio = dataInicio;
    }

    public Aluno getAluno() {
        return aluno;
    }

    public void setAluno(Aluno aluno) {
        this.aluno = aluno;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }
}
