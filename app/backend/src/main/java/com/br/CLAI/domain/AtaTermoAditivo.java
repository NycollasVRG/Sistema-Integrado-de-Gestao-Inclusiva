package com.br.CLAI.domain;

import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Field;

/**
 * Subdocumento embutido em {@link AtaReuniao#getTermosAditivos()} (TA8.4).
 */
public class AtaTermoAditivo extends BaseEntity {

    @Transient
    private AtaReuniao ata;

    @Field("texto")
    private String texto;

    public AtaTermoAditivo() {
    }

    public AtaTermoAditivo(AtaReuniao ata, String texto) {
        this.ata = ata;
        this.texto = texto;
    }

    public AtaReuniao getAta() { return ata; }
    public void setAta(AtaReuniao ata) { this.ata = ata; }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
}
