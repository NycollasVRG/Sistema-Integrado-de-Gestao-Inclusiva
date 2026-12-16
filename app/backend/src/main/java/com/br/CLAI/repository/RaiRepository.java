package com.br.CLAI.repository;

import com.br.CLAI.domain.Rai;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RaiRepository extends SoftDeleteMongoRepository<Rai, UUID> {

    @Query("{ 'aluno_id': ?0, 'deleted': false }")
    List<Rai> findByAlunoId(UUID alunoId);

    @Query(value = "{ 'aluno_id': ?0, 'deleted': false }", sort = "{ 'criado_em': 1 }")
    List<Rai> findByAlunoIdOrderByCriadoEmAsc(UUID alunoId);
}
