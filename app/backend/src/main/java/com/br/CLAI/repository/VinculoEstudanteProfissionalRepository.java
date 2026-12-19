package com.br.CLAI.repository;

import com.br.CLAI.domain.VinculoEstudanteProfissional;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface VinculoEstudanteProfissionalRepository
        extends SoftDeleteMongoRepository<VinculoEstudanteProfissional, UUID>,
        VinculoEstudanteProfissionalRepositoryCustom {

    @Query("{ 'usuario_id': ?0, 'aluno_id': ?1, 'deleted': false }")
    Optional<VinculoEstudanteProfissional> findByUsuarioIdAndAlunoId(UUID usuarioId, UUID alunoId);

    @Query(value = "{ 'usuario_id': ?0, 'aluno_id': ?1, 'deleted': false }", exists = true)
    boolean existsByUsuarioIdAndAlunoId(UUID usuarioId, UUID alunoId);

    @Query(value = "{ 'usuario_id': ?0, 'deleted': false }", exists = true)
    boolean existsByUsuarioId(UUID usuarioId);

    @Query(value = "{ 'cargo_id': ?0, 'deleted': false }", exists = true)
    boolean existsByCargoId(UUID cargoId);

    @Query(value = "{ 'usuario_id': ?0, 'deleted': false }", count = true)
    long countByUsuarioId(UUID usuarioId);
}
