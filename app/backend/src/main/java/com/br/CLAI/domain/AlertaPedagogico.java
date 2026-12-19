package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.SeveridadeAlerta;
import com.br.CLAI.domain.enums.TipoAlertaPedagogico;
import com.br.CLAI.util.BuscaTextualUtils;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidade de alerta pedagógico e indicador de risco acadêmico do Dashboard CLAI (US 05 / Issue #106).
 */
@Document(collection = "alerta_pedagogico")
public class AlertaPedagogico extends BaseEntity {

    @DocumentReference
    @Field("aluno_id")
    private Aluno aluno;

    @Field("tipo_alerta")
    private TipoAlertaPedagogico tipoAlerta;

    @Field("severidade")
    private SeveridadeAlerta severidade;

    @Field("unidade")
    private String unidade;

    @Field("unidade_normalizada")
    private String unidadeNormalizada;

    @Field("curso")
    private String curso;

    @Field("curso_normalizado")
    private String cursoNormalizado;

    @Field("turma")
    private String turma;

    @Field("turma_normalizada")
    private String turmaNormalizada;

    @Field("descricao")
    private String descricao;

    @Field("descricao_hash")
    private String descricaoHash;

    @Field("tratado")
    private Boolean tratado = Boolean.FALSE;

    @Field("tratado_por")
    private UUID tratadoPor;

    @Field("tratado_em")
    private LocalDateTime tratadoEm;

    public AlertaPedagogico() {
    }

    public AlertaPedagogico(
            Aluno aluno,
            TipoAlertaPedagogico tipoAlerta,
            SeveridadeAlerta severidade,
            String unidade,
            String curso,
            String turma,
            String descricao
    ) {
        this.aluno = aluno;
        this.tipoAlerta = tipoAlerta;
        this.severidade = severidade;
        this.unidade = unidade;
        this.curso = curso;
        this.turma = turma;
        this.descricao = descricao;
        this.tratado = Boolean.FALSE;
        sincronizarCamposNormalizados();
    }

    public void sincronizarCamposNormalizados() {
        this.unidadeNormalizada = BuscaTextualUtils.normalizarTexto(this.unidade);
        this.cursoNormalizado = BuscaTextualUtils.normalizarTexto(this.curso);
        this.turmaNormalizada = BuscaTextualUtils.normalizarTexto(this.turma);
        this.descricaoHash = BuscaTextualUtils.sha256Hex(this.descricao);
    }

    public Aluno getAluno() {
        return aluno;
    }

    public void setAluno(Aluno aluno) {
        this.aluno = aluno;
    }

    public TipoAlertaPedagogico getTipoAlerta() {
        return tipoAlerta;
    }

    public void setTipoAlerta(TipoAlertaPedagogico tipoAlerta) {
        this.tipoAlerta = tipoAlerta;
    }

    public SeveridadeAlerta getSeveridade() {
        return severidade;
    }

    public void setSeveridade(SeveridadeAlerta severidade) {
        this.severidade = severidade;
    }

    public String getUnidade() {
        return unidade;
    }

    public void setUnidade(String unidade) {
        this.unidade = unidade;
        this.unidadeNormalizada = BuscaTextualUtils.normalizarTexto(unidade);
    }

    public String getUnidadeNormalizada() {
        return unidadeNormalizada;
    }

    public void setUnidadeNormalizada(String unidadeNormalizada) {
        this.unidadeNormalizada = unidadeNormalizada;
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

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
        this.descricaoHash = BuscaTextualUtils.sha256Hex(descricao);
    }

    public String getDescricaoHash() {
        return descricaoHash;
    }

    public void setDescricaoHash(String descricaoHash) {
        this.descricaoHash = descricaoHash;
    }

    public Boolean getTratado() {
        return tratado;
    }

    public void setTratado(Boolean tratado) {
        this.tratado = tratado;
    }

    public UUID getTratadoPor() {
        return tratadoPor;
    }

    public void setTratadoPor(UUID tratadoPor) {
        this.tratadoPor = tratadoPor;
    }

    public LocalDateTime getTratadoEm() {
        return tratadoEm;
    }

    public void setTratadoEm(LocalDateTime tratadoEm) {
        this.tratadoEm = tratadoEm;
    }
}
