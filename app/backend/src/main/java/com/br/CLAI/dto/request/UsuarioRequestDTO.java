package com.br.CLAI.dto.request;

import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioRequestDTO(
        @NotBlank(message = "O nome do usuário é obrigatório")
        @Size(min = 2, max = 100, message = "O nome do usuário deve ter entre 2 e 100 caracteres")
        String nome,

        @NotBlank(message = "O e-mail do usuário é obrigatório")
        @Email(message = "Informe um e-mail válido")
        @Size(max = 255, message = "O e-mail do usuário não pode exceder 255 caracteres")
        String email,

        @NotBlank(message = "A senha inicial é obrigatória")
        @Size(min = 8, max = 100, message = "A senha deve ter entre 8 e 100 caracteres")
        String senha,

        @NotNull(message = "O perfil de acesso é obrigatório")
        Role role,

        @NotNull(message = "O nível de restrição é obrigatório")
        NivelRestricao nivelRestricao,

        Boolean autorizacaoSaude,

        Boolean acessoAtivo
) {
}
