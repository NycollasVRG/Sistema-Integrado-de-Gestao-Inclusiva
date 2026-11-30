package com.br.CLAI.repository;

import com.br.CLAI.domain.Pea;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PeaRepository extends JpaRepository<Pea, UUID> {

    @Override
    @EntityGraph(attributePaths = {"acompanhamento", "acompanhamento.aluno", "pei"})
    List<Pea> findAll();

    @Override
    @EntityGraph(attributePaths = {"acompanhamento", "acompanhamento.aluno", "pei"})
    Optional<Pea> findById(UUID id);

    @EntityGraph(attributePaths = {"acompanhamento", "acompanhamento.aluno", "pei"})
    List<Pea> findByAcompanhamentoId(UUID acompanhamentoId);

    @EntityGraph(attributePaths = {"acompanhamento", "acompanhamento.aluno", "pei"})
    List<Pea> findByAcompanhamento_Aluno_Id(UUID alunoId);

    @EntityGraph(attributePaths = {"acompanhamento", "acompanhamento.aluno", "pei"})
    List<Pea> findByPeiId(UUID peiId);

    @EntityGraph(attributePaths = {"acompanhamento", "acompanhamento.aluno", "pei"})
    @Query("""
            SELECT p FROM Pea p
            WHERE EXISTS (
                SELECT 1 FROM VinculoEstudanteProfissional v
                WHERE v.aluno.id = p.acompanhamento.aluno.id
                  AND v.usuario.id = :usuarioId
            )
            """)
    List<Pea> findAllAcessiveisAoUsuario(@Param("usuarioId") UUID usuarioId);

    long countByAcompanhamento_Aluno_Id(UUID alunoId);
}
