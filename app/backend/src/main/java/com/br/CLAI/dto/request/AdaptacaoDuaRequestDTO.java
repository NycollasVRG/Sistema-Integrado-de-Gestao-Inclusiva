package com.br.CLAI.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record AdaptacaoDuaRequestDTO(
        @NotNull(message = "O ID do estudante é obrigatório.")
        UUID alunoId,

        @NotBlank(message = "O texto da prova é obrigatório para adaptação DUA.")
        @Size(max = 30000, message = "O texto da prova deve ter no máximo 30000 caracteres.")
        String textoProva,

        @Size(max = 50, message = "A lista de tags de deficiência não pode exceder 50 itens.")
        List<@Size(max = 100, message = "Cada tag deve ter no máximo 100 caracteres.") String> tagsDificuldade
) {
    public AdaptacaoDuaRequestDTO(UUID alunoId, String textoProva) {
        this(alunoId, textoProva, null);
    }
}

