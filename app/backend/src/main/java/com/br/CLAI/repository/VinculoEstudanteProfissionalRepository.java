package com.br.CLAI.repository;

import com.br.CLAI.domain.VinculoEstudanteProfissional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VinculoEstudanteProfissionalRepository extends JpaRepository<VinculoEstudanteProfissional, UUID> {

    @EntityGraph(attributePaths = {"usuario", "aluno", "cargo"})
    @Query("SELECT v FROM VinculoEstudanteProfissional v ORDER BY v.usuario.nome ASC, v.aluno.nomeCompleto ASC")
    List<VinculoEstudanteProfissional> findAllComDetalhes();

    @EntityGraph(attributePaths = {"usuario", "aluno", "cargo"})
    List<VinculoEstudanteProfissional> findByUsuarioIdOrderByAlunoNomeCompletoAsc(UUID usuarioId);

    @EntityGraph(attributePaths = {"usuario", "aluno", "cargo"})
    List<VinculoEstudanteProfissional> findByAlunoIdOrderByUsuarioNomeAsc(UUID alunoId);

    @EntityGraph(attributePaths = {"usuario", "aluno", "cargo"})
    Optional<VinculoEstudanteProfissional> findByUsuarioIdAndAlunoId(UUID usuarioId, UUID alunoId);

    boolean existsByUsuarioIdAndAlunoId(UUID usuarioId, UUID alunoId);

    boolean existsByUsuarioId(UUID usuarioId);

    boolean existsByCargoId(UUID cargoId);

    long countByUsuarioId(UUID usuarioId);

    @Query("SELECT v.usuario.id, COUNT(v.id) FROM VinculoEstudanteProfissional v GROUP BY v.usuario.id")
    List<Object[]> contarVinculosAgrupadosPorUsuario();

    @Query("SELECT v.aluno.id FROM VinculoEstudanteProfissional v WHERE v.usuario.id = :usuarioId")
    List<UUID> findAlunoIdsByUsuarioId(@Param("usuarioId") UUID usuarioId);
}
