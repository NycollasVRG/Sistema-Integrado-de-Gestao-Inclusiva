package com.br.CLAI.repository;

import com.br.CLAI.domain.EstudoDeCaso;
import com.br.CLAI.domain.enums.StatusEstudoCaso;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EstudoDeCasoRepository extends SoftDeleteMongoRepository<EstudoDeCaso, UUID> {

    @Query("{ 'aluno_id': ?0, 'deleted': false }")
    List<EstudoDeCaso> findByAlunoId(UUID alunoId);

    @Query("{ 'estudo_origem_id': ?0, 'deleted': false }")
    List<EstudoDeCaso> findByEstudoOrigemId(UUID estudoOrigemId);

    @Query(value = "{ 'aluno_id': ?0, 'status': ?1, 'deleted': false }", exists = true)
    boolean existsByAlunoIdAndStatus(UUID alunoId, StatusEstudoCaso status);

    @Query(value = "{ 'aluno_id': ?0, 'status': ?1, '_id': { '$ne': ?2 }, 'deleted': false }", exists = true)
    boolean existsByAlunoIdAndStatusAndIdNot(UUID alunoId, StatusEstudoCaso status, UUID id);
}
