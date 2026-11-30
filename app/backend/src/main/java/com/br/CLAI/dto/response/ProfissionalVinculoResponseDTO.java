package com.br.CLAI.dto.response;

import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;

import java.util.UUID;

public record ProfissionalVinculoResponseDTO(
        UUID id,
        String nome,
        String username,
        Role role,
        NivelRestricao nivelRestricao,
        Boolean acessoAtivo,
        long totalEstudantesVinculados,
        String escopoVinculo
) {
    public static ProfissionalVinculoResponseDTO fromEntity(Usuario usuario, long totalVinculos) {
        return new ProfissionalVinculoResponseDTO(
                usuario.getId(),
                usuario.getNome(),
                usuario.getUsername(),
                usuario.getRole(),
                usuario.getNivelRestricao(),
                usuario.getAcessoAtivo(),
                totalVinculos,
                resolverEscopoVinculo(usuario.getRole())
        );
    }

    public static String resolverEscopoVinculo(Role role) {
        if (role == Role.PROFESSOR || role == Role.ALUNO_APOIADOR) {
            return "SEMPRE";
        }
        if (role == Role.CLAI_PSICOPEDAGOGO) {
            return "QUANDO_VINCULADO";
        }
        return "ACESSO_TOTAL";
    }
}
