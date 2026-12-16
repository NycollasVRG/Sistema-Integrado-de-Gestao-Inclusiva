package com.br.CLAI.domain;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;
import java.util.UUID;

@Document(collection = "pea")
public class Pea extends BaseEntity {

    @DocumentReference
    @Field("acompanhamento_id")
    private Acompanhamento acompanhamento;

    @Field("aluno_id")
    private UUID alunoId;

    @DocumentReference
    @Field("pei_id")
    private Pei pei;

    @Field("disciplina_id")
    private UUID disciplinaId;

    @Field("componente_curricular")
    private String componenteCurricular;

    @Field("semestre_ano")
    private String semestreAno;

    @Field("docente")
    private String docente;

    @Field("objetivo_geral")
    private String objetivoGeral;

    @Field("objetivos_especificos")
    private String objetivosEspecificos;

    @Field("conteudos_programaticos")
    private String conteudosProgramaticos;

    @Field("metodologia")
    private String metodologia;

    @Field("avaliacao")
    private String avaliacao;

    @Field("bibliografia_basica")
    private String bibliografiaBasica;

    @Field("bibliografia_complementar")
    private String bibliografiaComplementar;

    @Field("assinatura_docente")
    private String assinaturaDocente;

    @Field("data_assinatura")
    private LocalDate dataAssinatura;

    public Pea() {
    }

    public Pea(Acompanhamento acompanhamento, UUID disciplinaId, String objetivoGeral, String metodologia, String avaliacao) {
        setAcompanhamento(acompanhamento);
        this.disciplinaId = disciplinaId;
        this.objetivoGeral = objetivoGeral;
        this.metodologia = metodologia;
        this.avaliacao = avaliacao;
    }

    public Pea(
            Acompanhamento acompanhamento,
            Pei pei,
            UUID disciplinaId,
            String componenteCurricular,
            String semestreAno,
            String docente,
            String objetivoGeral,
            String objetivosEspecificos,
            String conteudosProgramaticos,
            String metodologia,
            String avaliacao,
            String bibliografiaBasica,
            String bibliografiaComplementar) {
        setAcompanhamento(acompanhamento);
        this.pei = pei;
        this.disciplinaId = disciplinaId;
        this.componenteCurricular = componenteCurricular;
        this.semestreAno = semestreAno;
        this.docente = docente;
        this.objetivoGeral = objetivoGeral;
        this.objetivosEspecificos = objetivosEspecificos;
        this.conteudosProgramaticos = conteudosProgramaticos;
        this.metodologia = metodologia;
        this.avaliacao = avaliacao;
        this.bibliografiaBasica = bibliografiaBasica;
        this.bibliografiaComplementar = bibliografiaComplementar;
    }

    public void sincronizarAlunoId() {
        if (this.acompanhamento != null && this.acompanhamento.getAluno() != null) {
            this.alunoId = this.acompanhamento.getAluno().getId();
        }
    }

    public Acompanhamento getAcompanhamento() {
        return acompanhamento;
    }

    public void setAcompanhamento(Acompanhamento acompanhamento) {
        this.acompanhamento = acompanhamento;
        sincronizarAlunoId();
    }

    public UUID getAlunoId() {
        return alunoId;
    }

    public void setAlunoId(UUID alunoId) {
        this.alunoId = alunoId;
    }

    public Pei getPei() {
        return pei;
    }

    public void setPei(Pei pei) {
        this.pei = pei;
    }

    public UUID getDisciplinaId() {
        return disciplinaId;
    }

    public void setDisciplinaId(UUID disciplinaId) {
        this.disciplinaId = disciplinaId;
    }

    public String getComponenteCurricular() {
        return componenteCurricular;
    }

    public void setComponenteCurricular(String componenteCurricular) {
        this.componenteCurricular = componenteCurricular;
    }

    public String getSemestreAno() {
        return semestreAno;
    }

    public void setSemestreAno(String semestreAno) {
        this.semestreAno = semestreAno;
    }

    public String getDocente() {
        return docente;
    }

    public void setDocente(String docente) {
        this.docente = docente;
    }

    public String getObjetivoGeral() {
        return objetivoGeral;
    }

    public void setObjetivoGeral(String objetivoGeral) {
        this.objetivoGeral = objetivoGeral;
    }

    public String getObjetivosEspecificos() {
        return objetivosEspecificos;
    }

    public void setObjetivosEspecificos(String objetivosEspecificos) {
        this.objetivosEspecificos = objetivosEspecificos;
    }

    public String getConteudosProgramaticos() {
        return conteudosProgramaticos;
    }

    public void setConteudosProgramaticos(String conteudosProgramaticos) {
        this.conteudosProgramaticos = conteudosProgramaticos;
    }

    public String getMetodologia() {
        return metodologia;
    }

    public void setMetodologia(String metodologia) {
        this.metodologia = metodologia;
    }

    public String getAvaliacao() {
        return avaliacao;
    }

    public void setAvaliacao(String avaliacao) {
        this.avaliacao = avaliacao;
    }

    public String getBibliografiaBasica() {
        return bibliografiaBasica;
    }

    public void setBibliografiaBasica(String bibliografiaBasica) {
        this.bibliografiaBasica = bibliografiaBasica;
    }

    public String getBibliografiaComplementar() {
        return bibliografiaComplementar;
    }

    public void setBibliografiaComplementar(String bibliografiaComplementar) {
        this.bibliografiaComplementar = bibliografiaComplementar;
    }

    public String getAssinaturaDocente() {
        return assinaturaDocente;
    }

    public void setAssinaturaDocente(String assinaturaDocente) {
        this.assinaturaDocente = assinaturaDocente;
    }

    public LocalDate getDataAssinatura() {
        return dataAssinatura;
    }

    public void setDataAssinatura(LocalDate dataAssinatura) {
        this.dataAssinatura = dataAssinatura;
    }
}
