package com.br.CLAI.repository;

import com.br.CLAI.domain.VinculoEstudanteProfissional;

import java.util.List;
import java.util.UUID;

public interface VinculoEstudanteProfissionalRepositoryCustom {

    List<VinculoEstudanteProfissional> findAllComDetalhes();

    List<VinculoEstudanteProfissional> findByUsuarioIdOrderByAlunoNomeCompletoAsc(UUID usuarioId);

    List<VinculoEstudanteProfissional> findByAlunoIdOrderByUsuarioNomeAsc(UUID alunoId);

    List<Object[]> contarVinculosAgrupadosPorUsuario();

    List<UUID> findAlunoIdsByUsuarioId(UUID usuarioId);
}
