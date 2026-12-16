package com.br.CLAI.repository;

import com.br.CLAI.domain.Aluno;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface AlunoRepositoryCustom {

    Page<Aluno> buscarComFiltros(String termo, String curso, String turma, String tag, Boolean ativo, Pageable pageable);

    Page<Aluno> buscarComFiltrosPorUsuario(
            String termo,
            String curso,
            String turma,
            String tag,
            Boolean ativo,
            UUID usuarioId,
            Pageable pageable
    );
}
