package com.br.CLAI.repository;

import com.br.CLAI.domain.Acompanhamento;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AcompanhamentoRepository extends JpaRepository<Acompanhamento, UUID> {

    @Override
    @EntityGraph(attributePaths = {"aluno"})
    Optional<Acompanhamento> findById(UUID id);

    @EntityGraph(attributePaths = {"aluno"})
    List<Acompanhamento> findByAlunoId(UUID alunoId);
}
