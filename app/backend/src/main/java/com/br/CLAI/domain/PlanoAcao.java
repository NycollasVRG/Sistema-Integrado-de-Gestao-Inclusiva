package com.br.CLAI.domain;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDate;
import java.util.UUID;

@Document(collection = "plano_acao")
public class PlanoAcao extends BaseEntity {

    @DocumentReference
    @Field("acompanhamento_id")
    private Acompanhamento acompanhamento;

    @Field("aluno_id")
    private UUID alunoId;

    @Field("periodo_letivo")
    private String periodoLetivo;

    @Field("periodo_ingresso")
    private String periodoIngresso;

    @Field("data_nascimento")
    private LocalDate dataNascimento;

    @Field("telefone_estudante")
    private String telefoneEstudante;

    @Field("email_estudante")
    private String emailEstudante;

    @Field("nome_responsavel")
    private String nomeResponsavel;

    @Field("grau_parentesco_responsavel")
    private String grauParentescoResponsavel;

    @Field("telefone_responsavel")
    private String telefoneResponsavel;

    @Field("email_responsavel")
    private String emailResponsavel;

    @Field("possui_comorbidade")
    private Boolean possuiComorbidade;

    @Field("comorbidade_detalhes")
    private String comorbidadeDetalhes;

    @Field("usa_medicacao_continua")
    private Boolean usaMedicacaoContinua;

    @Field("medicacao_detalhes")
    private String medicacaoDetalhes;

    @Field("frequenta_servicos_apoio")
    private Boolean frequentaServicosApoio;

    @Field("servicos_apoio_detalhes")
    private String servicosApoioDetalhes;

    @Field("apresentou_documentos_comprobatorios")
    private Boolean apresentouDocumentosComprobatorios;

    @Field("documentos_comprobatorios_detalhes")
    private String documentosComprobatoriosDetalhes;

    @Field("identificacao_necessidades_especificas")
    private String identificacaoNecessidadesEspecificas;

    @Field("relato_percurso_educacional")
    private String relatoPercursoEducacional;

    @Field("demandas_identificadas")
    private String demandasIdentificadas;

    @Field("propostas_intervencao")
    private String propostasIntervencao;

    @Field("assinatura_coordenador_clai")
    private String assinaturaCoordenadorClai;

    @Field("data_assinatura")
    private LocalDate dataAssinatura;

    public PlanoAcao() {
    }

    public PlanoAcao(Acompanhamento acompanhamento, String demandasIdentificadas, String propostasIntervencao) {
        setAcompanhamento(acompanhamento);
        this.demandasIdentificadas = demandasIdentificadas;
        this.propostasIntervencao = propostasIntervencao;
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

    public String getPeriodoLetivo() {
        return periodoLetivo;
    }

    public void setPeriodoLetivo(String periodoLetivo) {
        this.periodoLetivo = periodoLetivo;
    }

    public String getPeriodoIngresso() {
        return periodoIngresso;
    }

    public void setPeriodoIngresso(String periodoIngresso) {
        this.periodoIngresso = periodoIngresso;
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    public void setDataNascimento(LocalDate dataNascimento) {
        this.dataNascimento = dataNascimento;
    }

    public String getTelefoneEstudante() {
        return telefoneEstudante;
    }

    public void setTelefoneEstudante(String telefoneEstudante) {
        this.telefoneEstudante = telefoneEstudante;
    }

    public String getEmailEstudante() {
        return emailEstudante;
    }

    public void setEmailEstudante(String emailEstudante) {
        this.emailEstudante = emailEstudante;
    }

    public String getNomeResponsavel() {
        return nomeResponsavel;
    }

    public void setNomeResponsavel(String nomeResponsavel) {
        this.nomeResponsavel = nomeResponsavel;
    }

    public String getGrauParentescoResponsavel() {
        return grauParentescoResponsavel;
    }

    public void setGrauParentescoResponsavel(String grauParentescoResponsavel) {
        this.grauParentescoResponsavel = grauParentescoResponsavel;
    }

    public String getTelefoneResponsavel() {
        return telefoneResponsavel;
    }

    public void setTelefoneResponsavel(String telefoneResponsavel) {
        this.telefoneResponsavel = telefoneResponsavel;
    }

    public String getEmailResponsavel() {
        return emailResponsavel;
    }

    public void setEmailResponsavel(String emailResponsavel) {
        this.emailResponsavel = emailResponsavel;
    }

    public Boolean getPossuiComorbidade() {
        return possuiComorbidade;
    }

    public void setPossuiComorbidade(Boolean possuiComorbidade) {
        this.possuiComorbidade = possuiComorbidade;
    }

    public String getComorbidadeDetalhes() {
        return comorbidadeDetalhes;
    }

    public void setComorbidadeDetalhes(String comorbidadeDetalhes) {
        this.comorbidadeDetalhes = comorbidadeDetalhes;
    }

    public Boolean getUsaMedicacaoContinua() {
        return usaMedicacaoContinua;
    }

    public void setUsaMedicacaoContinua(Boolean usaMedicacaoContinua) {
        this.usaMedicacaoContinua = usaMedicacaoContinua;
    }

    public String getMedicacaoDetalhes() {
        return medicacaoDetalhes;
    }

    public void setMedicacaoDetalhes(String medicacaoDetalhes) {
        this.medicacaoDetalhes = medicacaoDetalhes;
    }

    public Boolean getFrequentaServicosApoio() {
        return frequentaServicosApoio;
    }

    public void setFrequentaServicosApoio(Boolean frequentaServicosApoio) {
        this.frequentaServicosApoio = frequentaServicosApoio;
    }

    public String getServicosApoioDetalhes() {
        return servicosApoioDetalhes;
    }

    public void setServicosApoioDetalhes(String servicosApoioDetalhes) {
        this.servicosApoioDetalhes = servicosApoioDetalhes;
    }

    public Boolean getApresentouDocumentosComprobatorios() {
        return apresentouDocumentosComprobatorios;
    }

    public void setApresentouDocumentosComprobatorios(Boolean apresentouDocumentosComprobatorios) {
        this.apresentouDocumentosComprobatorios = apresentouDocumentosComprobatorios;
    }

    public String getDocumentosComprobatoriosDetalhes() {
        return documentosComprobatoriosDetalhes;
    }

    public void setDocumentosComprobatoriosDetalhes(String documentosComprobatoriosDetalhes) {
        this.documentosComprobatoriosDetalhes = documentosComprobatoriosDetalhes;
    }

    public String getIdentificacaoNecessidadesEspecificas() {
        return identificacaoNecessidadesEspecificas;
    }

    public void setIdentificacaoNecessidadesEspecificas(String identificacaoNecessidadesEspecificas) {
        this.identificacaoNecessidadesEspecificas = identificacaoNecessidadesEspecificas;
    }

    public String getRelatoPercursoEducacional() {
        return relatoPercursoEducacional;
    }

    public void setRelatoPercursoEducacional(String relatoPercursoEducacional) {
        this.relatoPercursoEducacional = relatoPercursoEducacional;
    }

    public String getDemandasIdentificadas() {
        return demandasIdentificadas;
    }

    public void setDemandasIdentificadas(String demandasIdentificadas) {
        this.demandasIdentificadas = demandasIdentificadas;
    }

    public String getPropostasIntervencao() {
        return propostasIntervencao;
    }

    public void setPropostasIntervencao(String propostasIntervencao) {
        this.propostasIntervencao = propostasIntervencao;
    }

    public String getAssinaturaCoordenadorClai() {
        return assinaturaCoordenadorClai;
    }

    public void setAssinaturaCoordenadorClai(String assinaturaCoordenadorClai) {
        this.assinaturaCoordenadorClai = assinaturaCoordenadorClai;
    }

    public LocalDate getDataAssinatura() {
        return dataAssinatura;
    }

    public void setDataAssinatura(LocalDate dataAssinatura) {
        this.dataAssinatura = dataAssinatura;
    }
}
