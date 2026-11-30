package com.br.CLAI.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequestDTO(
        @NotBlank(message = "O username é obrigatório")
        @Size(max = 255, message = "O username não pode exceder 255 caracteres")
        String username,

        @NotBlank(message = "A senha é obrigatória")
        String senha
) {
}
