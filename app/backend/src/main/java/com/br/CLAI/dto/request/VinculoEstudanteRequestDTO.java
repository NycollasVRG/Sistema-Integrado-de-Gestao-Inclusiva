package com.br.CLAI.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record VinculoEstudanteRequestDTO(
        @NotNull(message = "O identificador do profissional (usuarioId) é obrigatório.")
        UUID usuarioId,

        @NotNull(message = "O identificador do estudante (alunoId) é obrigatório.")
        UUID alunoId,

        UUID cargoId,

        @Size(max = 500, message = "A observação deve ter no máximo 500 caracteres.")
        String observacao
) {
}
