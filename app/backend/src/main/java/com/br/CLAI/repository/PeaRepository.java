package com.br.CLAI.repository;

import com.br.CLAI.domain.Pea;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PeaRepository extends SoftDeleteMongoRepository<Pea, UUID>, PeaRepositoryCustom {

    @Query("{ 'acompanhamento_id': ?0, 'deleted': false }")
    List<Pea> findByAcompanhamentoId(UUID acompanhamentoId);

    @Query("{ 'aluno_id': ?0, 'deleted': false }")
    List<Pea> findByAcompanhamento_Aluno_Id(UUID alunoId);

    @Query("{ 'pei_id': ?0, 'deleted': false }")
    List<Pea> findByPeiId(UUID peiId);

    @Query(value = "{ 'aluno_id': ?0, 'deleted': false }", count = true)
    long countByAcompanhamento_Aluno_Id(UUID alunoId);
}
