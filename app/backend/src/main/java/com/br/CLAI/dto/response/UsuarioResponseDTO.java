package com.br.CLAI.dto.response;

import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;

import java.time.LocalDateTime;
import java.util.UUID;

public record UsuarioResponseDTO(
        UUID id,
        String nome,
        String username,
        String cpf,
        Role role,
        NivelRestricao nivelRestricao,
        Boolean autorizacaoSaude,
        Boolean acessoAtivo,
        Integer tokenVersion,
        Boolean sistema,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static UsuarioResponseDTO fromEntity(Usuario usuario) {
        return new UsuarioResponseDTO(
                usuario.getId(),
                usuario.getNome(),
                usuario.getUsername(),
                usuario.getCpf(),
                usuario.getRole(),
                usuario.getNivelRestricao(),
                usuario.getAutorizacaoSaude(),
                usuario.getAcessoAtivo(),
                usuario.getTokenVersion(),
                usuario.getSistema(),
                usuario.getCriadoEm(),
                usuario.getAtualizadoEm()
        );
    }
}
