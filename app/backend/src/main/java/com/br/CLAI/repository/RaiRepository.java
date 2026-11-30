package com.br.CLAI.repository;

import com.br.CLAI.domain.Rai;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RaiRepository extends JpaRepository<Rai, UUID> {

    @Override
    @EntityGraph(attributePaths = {"habilidadesDesenvolvidas"})
    Optional<Rai> findById(UUID id);

    @EntityGraph(attributePaths = {"habilidadesDesenvolvidas"})
    List<Rai> findByAlunoId(UUID alunoId);

    @EntityGraph(attributePaths = {"habilidadesDesenvolvidas"})
    List<Rai> findByAlunoIdOrderByCriadoEmAsc(UUID alunoId);
}
