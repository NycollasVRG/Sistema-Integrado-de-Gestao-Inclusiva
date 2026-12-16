package com.br.CLAI.domain;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;
import java.util.UUID;

public abstract class BaseEntity {

    @Id
    private UUID id;

    @Field("deleted")
    private boolean deleted = false;

    @CreatedDate
    @Field("criado_em")
    private LocalDateTime criadoEm;

    @LastModifiedDate
    @Field("atualizado_em")
    private LocalDateTime atualizadoEm;

    @Field("criado_por")
    private UUID criadoPor;

    @Field("atualizado_por")
    private UUID atualizadoPor;

    public BaseEntity() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public boolean getDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(LocalDateTime criadoEm) {
        this.criadoEm = criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public void setAtualizadoEm(LocalDateTime atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    public UUID getCriadoPor() {
        return criadoPor;
    }

    public void setCriadoPor(UUID criadoPor) {
        this.criadoPor = criadoPor;
    }

    public UUID getAtualizadoPor() {
        return atualizadoPor;
    }

    public void setAtualizadoPor(UUID atualizadoPor) {
        this.atualizadoPor = atualizadoPor;
    }
}
