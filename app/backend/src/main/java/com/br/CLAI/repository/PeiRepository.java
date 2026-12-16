package com.br.CLAI.repository;

import com.br.CLAI.domain.Pei;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PeiRepository extends SoftDeleteMongoRepository<Pei, UUID>, PeiRepositoryCustom {

    @Query("{ 'acompanhamento_id': ?0, 'deleted': false }")
    List<Pei> findByAcompanhamentoId(UUID acompanhamentoId);

    @Query("{ 'aluno_id': ?0, 'deleted': false }")
    List<Pei> findByAcompanhamento_Aluno_Id(UUID alunoId);

    @Query(value = "{ 'aluno_id': ?0, 'deleted': false }", count = true)
    long countByAcompanhamento_Aluno_Id(UUID alunoId);
}
