package com.br.CLAI.dto.request;

import jakarta.validation.constraints.NotNull;

public record UsuarioStatusRequestDTO(
        @NotNull(message = "O status de acesso é obrigatório")
        Boolean acessoAtivo
) {
}
