package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.Role;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Document(collection = "pei")
public class Pei extends BaseEntity {

    @DocumentReference
    @Field("acompanhamento_id")
    private Acompanhamento acompanhamento;

    @Field("aluno_id")
    private UUID alunoId;

    @Field("semestre_ano")
    private String semestreAno;

    @Field("historico_estudante")
    private String historicoEstudante;

    @Field("necessidades_especificas")
    private String necessidadesEspecificas;

    @Field("habilidades_interesses")
    private String habilidadesInteresses;

    @Field("dificuldades_apresentadas")
    private String dificuldadesApresentadas;

    @Field("propostas_adaptacoes")
    private String propostasAdaptacoes;

    @Field("assinatura_clai")
    private String assinaturaClai;

    @Field("assinatura_setor_pedagogico")
    private String assinaturaSetorPedagogico;

    @Field("assinatura_coordenador_curso")
    private String assinaturaCoordenadorCurso;

    @Field("assinatura_estudante_responsavel")
    private String assinaturaEstudanteResponsavel;

    @Field("assinaturas_docentes")
    private String assinaturasDocentes;

    @Field("roles_permitidas_anexos")
    private Set<Role> rolesPermitidasAnexos = new LinkedHashSet<>();

    public Pei() {
    }

    public Pei(Acompanhamento acompanhamento, String habilidadesInteresses, String propostasAdaptacoes) {
        setAcompanhamento(acompanhamento);
        this.habilidadesInteresses = habilidadesInteresses;
        this.propostasAdaptacoes = propostasAdaptacoes;
    }

    public Pei(
            Acompanhamento acompanhamento,
            String semestreAno,
            String historicoEstudante,
            String necessidadesEspecificas,
            String habilidadesInteresses,
            String dificuldadesApresentadas,
            String propostasAdaptacoes) {
        setAcompanhamento(acompanhamento);
        this.semestreAno = semestreAno;
        this.historicoEstudante = historicoEstudante;
        this.necessidadesEspecificas = necessidadesEspecificas;
        this.habilidadesInteresses = habilidadesInteresses;
        this.dificuldadesApresentadas = dificuldadesApresentadas;
        this.propostasAdaptacoes = propostasAdaptacoes;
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

    public String getSemestreAno() {
        return semestreAno;
    }

    public void setSemestreAno(String semestreAno) {
        this.semestreAno = semestreAno;
    }

    public String getHistoricoEstudante() {
        return historicoEstudante;
    }

    public void setHistoricoEstudante(String historicoEstudante) {
        this.historicoEstudante = historicoEstudante;
    }

    public String getNecessidadesEspecificas() {
        return necessidadesEspecificas;
    }

    public void setNecessidadesEspecificas(String necessidadesEspecificas) {
        this.necessidadesEspecificas = necessidadesEspecificas;
    }

    public String getHabilidadesInteresses() {
        return habilidadesInteresses;
    }

    public void setHabilidadesInteresses(String habilidadesInteresses) {
        this.habilidadesInteresses = habilidadesInteresses;
    }

    public String getDificuldadesApresentadas() {
        return dificuldadesApresentadas;
    }

    public void setDificuldadesApresentadas(String dificuldadesApresentadas) {
        this.dificuldadesApresentadas = dificuldadesApresentadas;
    }

    public String getPropostasAdaptacoes() {
        return propostasAdaptacoes;
    }

    public void setPropostasAdaptacoes(String propostasAdaptacoes) {
        this.propostasAdaptacoes = propostasAdaptacoes;
    }

    public String getAssinaturaClai() {
        return assinaturaClai;
    }

    public void setAssinaturaClai(String assinaturaClai) {
        this.assinaturaClai = assinaturaClai;
    }

    public String getAssinaturaSetorPedagogico() {
        return assinaturaSetorPedagogico;
    }

    public void setAssinaturaSetorPedagogico(String assinaturaSetorPedagogico) {
        this.assinaturaSetorPedagogico = assinaturaSetorPedagogico;
    }

    public String getAssinaturaCoordenadorCurso() {
        return assinaturaCoordenadorCurso;
    }

    public void setAssinaturaCoordenadorCurso(String assinaturaCoordenadorCurso) {
        this.assinaturaCoordenadorCurso = assinaturaCoordenadorCurso;
    }

    public String getAssinaturaEstudanteResponsavel() {
        return assinaturaEstudanteResponsavel;
    }

    public void setAssinaturaEstudanteResponsavel(String assinaturaEstudanteResponsavel) {
        this.assinaturaEstudanteResponsavel = assinaturaEstudanteResponsavel;
    }

    public String getAssinaturasDocentes() {
        return assinaturasDocentes;
    }

    public void setAssinaturasDocentes(String assinaturasDocentes) {
        this.assinaturasDocentes = assinaturasDocentes;
    }

    public Set<Role> getRolesPermitidasAnexos() {
        return rolesPermitidasAnexos;
    }

    public void setRolesPermitidasAnexos(Set<Role> rolesPermitidasAnexos) {
        this.rolesPermitidasAnexos = rolesPermitidasAnexos != null
                ? new LinkedHashSet<>(rolesPermitidasAnexos)
                : new LinkedHashSet<>();
    }

    public boolean isRolePermitidaParaAnexos(Role role) {
        if (role == null) {
            return false;
        }
        if (role == Role.COORDENADOR) {
            return true;
        }
        return rolesPermitidasAnexos != null && rolesPermitidasAnexos.contains(role);
    }
}
