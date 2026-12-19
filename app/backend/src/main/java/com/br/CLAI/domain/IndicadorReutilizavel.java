package com.br.CLAI.domain;

import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Locale;

@Document(collection = "indicador_reutilizavel")
public class IndicadorReutilizavel extends BaseEntity {

    @Field("nome")
    private String nome;

    @Field("nome_normalizado")
    private String nomeNormalizado;

    @Field("descricao")
    private String descricao;

    public IndicadorReutilizavel() {
    }

    public IndicadorReutilizavel(String nome, String descricao) {
        setNome(nome);
        this.descricao = descricao;
    }

    public void sincronizarCamposNormalizados() {
        this.nomeNormalizado = this.nome != null
                ? this.nome.trim().toLowerCase(Locale.ROOT)
                : null;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
        sincronizarCamposNormalizados();
    }

    public String getNomeNormalizado() {
        return nomeNormalizado;
    }

    public void setNomeNormalizado(String nomeNormalizado) {
        this.nomeNormalizado = nomeNormalizado;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }
}
