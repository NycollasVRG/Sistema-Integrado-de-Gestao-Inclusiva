package com.br.CLAI.dto.request;

import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.validation.CpfValido;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioRequestDTO(
        @NotBlank(message = "O nome do usuário é obrigatório")
        @Size(min = 2, max = 100, message = "O nome do usuário deve ter entre 2 e 100 caracteres")
        String nome,

        @NotBlank(message = "O CPF do usuário é obrigatório")
        @CpfValido(message = "Informe um CPF válido")
        String cpf,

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
