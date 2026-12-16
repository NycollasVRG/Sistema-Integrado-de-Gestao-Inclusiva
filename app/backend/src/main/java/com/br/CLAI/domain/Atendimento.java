package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.TipoAtendimento;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;

/**
 * Registro de atendimento diário prestado a um estudante (US 04).
 * Herda auditoria e soft delete de {@link BaseEntity}. A autoria ({@code criadoPor}) e o
 * instante de criação ({@code criadoEm}) sustentam a trava de edição de 24h.
 */
@Document(collection = "atendimento")
public class Atendimento extends BaseEntity {

    @DocumentReference
    @Field("aluno_id")
    private Aluno aluno;

    @Field("tipo_atendimento")
    private TipoAtendimento tipoAtendimento;

    @Field("data_atendimento")
    private LocalDate dataAtendimento;

    @Field("profissional_responsavel")
    private String profissionalResponsavel;

    @Field("descricao")
    private String descricao;

    @Field("encaminhamentos")
    private String encaminhamentos;

    public Atendimento() {
    }

    public Atendimento(Aluno aluno,
                       TipoAtendimento tipoAtendimento,
                       LocalDate dataAtendimento,
                       String profissionalResponsavel,
                       String descricao,
                       String encaminhamentos) {
        this.aluno = aluno;
        this.tipoAtendimento = tipoAtendimento;
        this.dataAtendimento = dataAtendimento;
        this.profissionalResponsavel = profissionalResponsavel;
        this.descricao = descricao;
        this.encaminhamentos = encaminhamentos;
    }

    public Aluno getAluno() {
        return aluno;
    }

    public void setAluno(Aluno aluno) {
        this.aluno = aluno;
    }

    public TipoAtendimento getTipoAtendimento() {
        return tipoAtendimento;
    }

    public void setTipoAtendimento(TipoAtendimento tipoAtendimento) {
        this.tipoAtendimento = tipoAtendimento;
    }

    public LocalDate getDataAtendimento() {
        return dataAtendimento;
    }

    public void setDataAtendimento(LocalDate dataAtendimento) {
        this.dataAtendimento = dataAtendimento;
    }

    public String getProfissionalResponsavel() {
        return profissionalResponsavel;
    }

    public void setProfissionalResponsavel(String profissionalResponsavel) {
        this.profissionalResponsavel = profissionalResponsavel;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getEncaminhamentos() {
        return encaminhamentos;
    }

    public void setEncaminhamentos(String encaminhamentos) {
        this.encaminhamentos = encaminhamentos;
    }
}
