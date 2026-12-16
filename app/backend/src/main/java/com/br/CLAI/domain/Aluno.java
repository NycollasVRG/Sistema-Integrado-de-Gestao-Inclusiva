package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.StatusAluno;
import com.br.CLAI.util.BuscaTextualUtils;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Document(collection = "aluno")
public class Aluno extends BaseEntity {

    @Field("nome")
    private String nomeCompleto;

    @Field("nome_normalizado")
    private String nomeNormalizado;

    @Field("matricula")
    private String matricula;

    @Field("matricula_normalizada")
    private String matriculaNormalizada;

    @Field("cpf")
    private String cpf;

    @Field("curso")
    private String curso;

    @Field("curso_normalizado")
    private String cursoNormalizado;

    @Field("turma")
    private String turma;

    @Field("turma_normalizada")
    private String turmaNormalizada;

    @Field("foto_url")
    private String fotoUrl;

    @Field("status")
    private StatusAluno status = StatusAluno.ATIVO;

    /**
     * Inativação lógica de negócio (US 12). Não confundir com o soft delete (campo "deleted"),
     * que esconde o documento das consultas.
     */
    @Field("ativo")
    private Boolean ativo = Boolean.TRUE;

    @DocumentReference
    @Field("tags_dificuldade_ids")
    private Set<IndicadorReutilizavel> tagsDificuldade = new LinkedHashSet<>();

    @Field("tags_nomes_normalizados")
    private List<String> tagsNomesNormalizados = new ArrayList<>();

    public Aluno() {
    }

    public Aluno(String nomeCompleto, String matricula) {
        setNomeCompleto(nomeCompleto);
        setMatricula(matricula);
    }

    public void sincronizarCamposNormalizados() {
        this.nomeNormalizado = BuscaTextualUtils.normalizarTexto(this.nomeCompleto);
        this.matriculaNormalizada = BuscaTextualUtils.normalizarTexto(this.matricula);
        this.cursoNormalizado = BuscaTextualUtils.normalizarTexto(this.curso);
        this.turmaNormalizada = BuscaTextualUtils.normalizarTexto(this.turma);
        List<String> nomes = new ArrayList<>();
        if (this.tagsDificuldade != null) {
            for (IndicadorReutilizavel tag : this.tagsDificuldade) {
                if (tag != null && tag.getNome() != null && !tag.getNome().isBlank()) {
                    nomes.add(BuscaTextualUtils.normalizarTexto(tag.getNome()));
                }
            }
        }
        this.tagsNomesNormalizados = nomes;
    }

    public String getNomeCompleto() {
        return nomeCompleto;
    }

    public void setNomeCompleto(String nomeCompleto) {
        this.nomeCompleto = nomeCompleto;
        this.nomeNormalizado = BuscaTextualUtils.normalizarTexto(nomeCompleto);
    }

    public String getNomeNormalizado() {
        return nomeNormalizado;
    }

    public void setNomeNormalizado(String nomeNormalizado) {
        this.nomeNormalizado = nomeNormalizado;
    }

    public String getMatricula() {
        return matricula;
    }

    public void setMatricula(String matricula) {
        this.matricula = matricula;
        this.matriculaNormalizada = BuscaTextualUtils.normalizarTexto(matricula);
    }

    public String getMatriculaNormalizada() {
        return matriculaNormalizada;
    }

    public void setMatriculaNormalizada(String matriculaNormalizada) {
        this.matriculaNormalizada = matriculaNormalizada;
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = cpf;
    }

    public String getCurso() {
        return curso;
    }

    public void setCurso(String curso) {
        this.curso = curso;
        this.cursoNormalizado = BuscaTextualUtils.normalizarTexto(curso);
    }

    public String getCursoNormalizado() {
        return cursoNormalizado;
    }

    public void setCursoNormalizado(String cursoNormalizado) {
        this.cursoNormalizado = cursoNormalizado;
    }

    public String getTurma() {
        return turma;
    }

    public void setTurma(String turma) {
        this.turma = turma;
        this.turmaNormalizada = BuscaTextualUtils.normalizarTexto(turma);
    }

    public String getTurmaNormalizada() {
        return turmaNormalizada;
    }

    public void setTurmaNormalizada(String turmaNormalizada) {
        this.turmaNormalizada = turmaNormalizada;
    }

    public String getFotoUrl() {
        return fotoUrl;
    }

    public void setFotoUrl(String fotoUrl) {
        this.fotoUrl = fotoUrl;
    }

    public StatusAluno getStatus() {
        return status;
    }

    public void setStatus(StatusAluno status) {
        this.status = status;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }

    public Set<IndicadorReutilizavel> getTagsDificuldade() {
        return tagsDificuldade;
    }

    public void setTagsDificuldade(Set<IndicadorReutilizavel> tagsDificuldade) {
        this.tagsDificuldade = tagsDificuldade != null ? tagsDificuldade : new LinkedHashSet<>();
        sincronizarCamposNormalizados();
    }

    public List<String> getTagsNomesNormalizados() {
        return tagsNomesNormalizados;
    }

    public void setTagsNomesNormalizados(List<String> tagsNomesNormalizados) {
        this.tagsNomesNormalizados = tagsNomesNormalizados != null ? tagsNomesNormalizados : new ArrayList<>();
    }
}
