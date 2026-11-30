package com.br.CLAI.dto.response;

import com.br.CLAI.domain.Aluno;
import com.br.CLAI.domain.Cargo;
import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.VinculoEstudanteProfissional;
import com.br.CLAI.domain.enums.Role;

import java.time.LocalDateTime;
import java.util.UUID;

public record VinculoEstudanteResponseDTO(
        UUID id,
        UUID usuarioId,
        String usuarioNome,
        String usuarioUsername,
        Role usuarioRole,
        UUID cargoId,
        String cargoCodigo,
        String cargoNome,
        UUID alunoId,
        String alunoNome,
        String alunoMatricula,
        String alunoCurso,
        String alunoTurma,
        String observacao,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
    public static VinculoEstudanteResponseDTO fromEntity(VinculoEstudanteProfissional vinculo) {
        Usuario u = vinculo.getUsuario();
        Aluno a = vinculo.getAluno();
        Cargo c = vinculo.getCargo();
        return new VinculoEstudanteResponseDTO(
                vinculo.getId(),
                u != null ? u.getId() : null,
                u != null ? u.getNome() : null,
                u != null ? u.getUsername() : null,
                u != null ? u.getRole() : null,
                c != null ? c.getId() : null,
                c != null ? c.getCodigo() : null,
                c != null ? c.getNome() : null,
                a != null ? a.getId() : null,
                a != null ? a.getNomeCompleto() : null,
                a != null ? a.getMatricula() : null,
                a != null ? a.getCurso() : null,
                a != null ? a.getTurma() : null,
                vinculo.getObservacao(),
                vinculo.getCriadoEm(),
                vinculo.getAtualizadoEm()
        );
    }
}
