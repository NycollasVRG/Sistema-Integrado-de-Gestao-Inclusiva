package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.StatusAluno;
import com.br.CLAI.domain.enums.StatusIndicacao;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Indicação direta de um estudante por demanda espontânea (US 10).
 * Coloca o aluno em triagem ({@link StatusAluno#EM_TRIAGEM}) e aguarda decisão da equipe CLAI.
 */
@Document(collection = "indicacao")
public class Indicacao extends BaseEntity {

    @DocumentReference
    @Field("aluno_id")
    private Aluno aluno;

    @DocumentReference
    @Field("solicitante_id")
    private Usuario solicitante;

    @Field("justificativa_pedagogica")
    private String justificativaPedagogica;

    @Field("disciplinas_observadas")
    private Set<String> disciplinasObservadas = new LinkedHashSet<>();

    @Field("status")
    private StatusIndicacao status = StatusIndicacao.PENDENTE;

    @Field("justificativa_decisao")
    private String justificativaDecisao;

    @Field("decidido_por")
    private UUID decididoPor;

    @Field("decidido_em")
    private LocalDateTime decididoEm;

    @Field("status_aluno_anterior")
    private StatusAluno statusAlunoAnterior;

    @DocumentReference
    @Field("estudo_de_caso_id")
    private EstudoDeCaso estudoDeCaso;

    public Indicacao() {
    }

    public Indicacao(Aluno aluno,
                     Usuario solicitante,
                     String justificativaPedagogica,
                     Collection<String> disciplinasObservadas,
                     StatusAluno statusAlunoAnterior) {
        this.aluno = aluno;
        this.solicitante = solicitante;
        this.justificativaPedagogica = justificativaPedagogica;
        setDisciplinasObservadas(disciplinasObservadas);
        this.status = StatusIndicacao.PENDENTE;
        this.statusAlunoAnterior = statusAlunoAnterior;
    }

    public Aluno getAluno() {
        return aluno;
    }

    public void setAluno(Aluno aluno) {
        this.aluno = aluno;
    }

    public Usuario getSolicitante() {
        return solicitante;
    }

    public void setSolicitante(Usuario solicitante) {
        this.solicitante = solicitante;
    }

    public String getJustificativaPedagogica() {
        return justificativaPedagogica;
    }

    public void setJustificativaPedagogica(String justificativaPedagogica) {
        this.justificativaPedagogica = justificativaPedagogica;
    }

    public Set<String> getDisciplinasObservadas() {
        return disciplinasObservadas;
    }

    public void setDisciplinasObservadas(Collection<String> disciplinasObservadas) {
        this.disciplinasObservadas = disciplinasObservadas != null
                ? new LinkedHashSet<>(disciplinasObservadas)
                : new LinkedHashSet<>();
    }

    public StatusIndicacao getStatus() {
        return status;
    }

    public void setStatus(StatusIndicacao status) {
        this.status = status;
    }

    public String getJustificativaDecisao() {
        return justificativaDecisao;
    }

    public void setJustificativaDecisao(String justificativaDecisao) {
        this.justificativaDecisao = justificativaDecisao;
    }

    public UUID getDecididoPor() {
        return decididoPor;
    }

    public void setDecididoPor(UUID decididoPor) {
        this.decididoPor = decididoPor;
    }

    public LocalDateTime getDecididoEm() {
        return decididoEm;
    }

    public void setDecididoEm(LocalDateTime decididoEm) {
        this.decididoEm = decididoEm;
    }

    public StatusAluno getStatusAlunoAnterior() {
        return statusAlunoAnterior;
    }

    public void setStatusAlunoAnterior(StatusAluno statusAlunoAnterior) {
        this.statusAlunoAnterior = statusAlunoAnterior;
    }

    public EstudoDeCaso getEstudoDeCaso() {
        return estudoDeCaso;
    }

    public void setEstudoDeCaso(EstudoDeCaso estudoDeCaso) {
        this.estudoDeCaso = estudoDeCaso;
    }
}
