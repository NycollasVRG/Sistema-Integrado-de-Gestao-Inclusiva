package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.NivelRestricao;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Locale;

/**
 * Entidade de domínio representando um cargo institucional no SIGI/CLAI.
 * Os cargos estruturais de RBAC possuem {@code sistema = true} e são protegidos contra exclusão
 * ou alteração de código identificador.
 */
@Document(collection = "cargo")
public class Cargo extends BaseEntity {

    @Field("codigo")
    private String codigo;

    @Field("codigo_normalizado")
    private String codigoNormalizado;

    @Field("nome")
    private String nome;

    @Field("descricao")
    private String descricao;

    @Field("nivel_restricao_padrao")
    private NivelRestricao nivelRestricaoPadrao;

    @Field("autorizacao_saude_padrao")
    private Boolean autorizacaoSaudePadrao = Boolean.FALSE;

    @Field("ativo")
    private Boolean ativo = Boolean.TRUE;

    @Field("sistema")
    private Boolean sistema = Boolean.FALSE;

    public Cargo() {
    }

    public Cargo(
            String codigo,
            String nome,
            String descricao,
            NivelRestricao nivelRestricaoPadrao,
            Boolean autorizacaoSaudePadrao,
            Boolean ativo,
            Boolean sistema
    ) {
        setCodigo(codigo);
        this.nome = nome;
        this.descricao = descricao;
        this.nivelRestricaoPadrao = nivelRestricaoPadrao;
        this.autorizacaoSaudePadrao = autorizacaoSaudePadrao != null ? autorizacaoSaudePadrao : Boolean.FALSE;
        this.ativo = ativo != null ? ativo : Boolean.TRUE;
        this.sistema = sistema != null ? sistema : Boolean.FALSE;
    }

    public void sincronizarCamposNormalizados() {
        this.codigoNormalizado = this.codigo != null
                ? this.codigo.trim().toUpperCase(Locale.ROOT)
                : null;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
        sincronizarCamposNormalizados();
    }

    public String getCodigoNormalizado() {
        return codigoNormalizado;
    }

    public void setCodigoNormalizado(String codigoNormalizado) {
        this.codigoNormalizado = codigoNormalizado;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public NivelRestricao getNivelRestricaoPadrao() {
        return nivelRestricaoPadrao;
    }

    public void setNivelRestricaoPadrao(NivelRestricao nivelRestricaoPadrao) {
        this.nivelRestricaoPadrao = nivelRestricaoPadrao;
    }

    public Boolean getAutorizacaoSaudePadrao() {
        return autorizacaoSaudePadrao;
    }

    public void setAutorizacaoSaudePadrao(Boolean autorizacaoSaudePadrao) {
        this.autorizacaoSaudePadrao = autorizacaoSaudePadrao;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }

    public Boolean getSistema() {
        return sistema;
    }

    public void setSistema(Boolean sistema) {
        this.sistema = sistema;
    }
}
