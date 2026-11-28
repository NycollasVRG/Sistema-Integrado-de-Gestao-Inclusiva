package com.br.CLAI.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record SincronizarVinculosRequestDTO(
        @NotNull(message = "A lista de estudantes (alunosIds) é obrigatória.")
        List<UUID> alunosIds,

        UUID cargoId,

        @Size(max = 500, message = "A observação deve ter no máximo 500 caracteres.")
        String observacao
) {
}
