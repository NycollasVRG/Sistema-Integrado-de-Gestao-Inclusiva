package com.br.CLAI.repository;

import com.br.CLAI.domain.Pei;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PeiRepository extends JpaRepository<Pei, UUID> {

    @Override
    @EntityGraph(attributePaths = {"acompanhamento", "acompanhamento.aluno", "rolesPermitidasAnexos"})
    List<Pei> findAll();

    @Override
    @EntityGraph(attributePaths = {"acompanhamento", "acompanhamento.aluno", "rolesPermitidasAnexos"})
    Optional<Pei> findById(UUID id);

    @EntityGraph(attributePaths = {"acompanhamento", "acompanhamento.aluno", "rolesPermitidasAnexos"})
    List<Pei> findByAcompanhamentoId(UUID acompanhamentoId);

    @EntityGraph(attributePaths = {"acompanhamento", "acompanhamento.aluno", "rolesPermitidasAnexos"})
    List<Pei> findByAcompanhamento_Aluno_Id(UUID alunoId);

    @EntityGraph(attributePaths = {"acompanhamento", "acompanhamento.aluno", "rolesPermitidasAnexos"})
    @Query("""
            SELECT p FROM Pei p
            WHERE EXISTS (
                SELECT 1 FROM VinculoEstudanteProfissional v
                WHERE v.aluno.id = p.acompanhamento.aluno.id
                  AND v.usuario.id = :usuarioId
            )
            """)
    List<Pei> findAllAcessiveisAoUsuario(@Param("usuarioId") UUID usuarioId);

    long countByAcompanhamento_Aluno_Id(UUID alunoId);
}
