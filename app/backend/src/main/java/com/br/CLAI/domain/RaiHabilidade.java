package com.br.CLAI.domain;

import com.br.CLAI.domain.enums.NivelAprendizado;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Subdocumento embutido em {@link Rai#getHabilidadesDesenvolvidas()}.
 */
public class RaiHabilidade extends BaseEntity {

    @Transient
    private Rai rai;

    @Field("ordem")
    private Integer ordem = 0;

    @Field("habilidade_desenvolvida")
    private String habilidadeDesenvolvida;

    @Field("nivel_aprendizado")
    private NivelAprendizado nivelAprendizado = NivelAprendizado.SATISFATORIO;

    @Field("observacoes")
    private String observacoes;

    public RaiHabilidade() {
    }

    public RaiHabilidade(Rai rai, Integer ordem, String habilidadeDesenvolvida,
                         NivelAprendizado nivelAprendizado, String observacoes) {
        this.rai = rai;
        this.ordem = ordem != null ? ordem : 0;
        this.habilidadeDesenvolvida = habilidadeDesenvolvida;
        this.nivelAprendizado = nivelAprendizado != null ? nivelAprendizado : NivelAprendizado.SATISFATORIO;
        this.observacoes = observacoes;
    }

    public Rai getRai() {
        return rai;
    }

    public void setRai(Rai rai) {
        this.rai = rai;
    }

    public Integer getOrdem() {
        return ordem;
    }

    public void setOrdem(Integer ordem) {
        this.ordem = ordem != null ? ordem : 0;
    }

    public String getHabilidadeDesenvolvida() {
        return habilidadeDesenvolvida;
    }

    public void setHabilidadeDesenvolvida(String habilidadeDesenvolvida) {
        this.habilidadeDesenvolvida = habilidadeDesenvolvida;
    }

    public NivelAprendizado getNivelAprendizado() {
        return nivelAprendizado;
    }

    public void setNivelAprendizado(NivelAprendizado nivelAprendizado) {
        this.nivelAprendizado = nivelAprendizado != null ? nivelAprendizado : NivelAprendizado.SATISFATORIO;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }
}
