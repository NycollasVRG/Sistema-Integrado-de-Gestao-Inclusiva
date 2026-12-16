package com.br.CLAI.repository;

import com.br.CLAI.domain.PlanoAcao;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PlanoAcaoRepository extends SoftDeleteMongoRepository<PlanoAcao, UUID>, PlanoAcaoRepositoryCustom {

    @Query("{ 'acompanhamento_id': ?0, 'deleted': false }")
    List<PlanoAcao> findByAcompanhamentoId(UUID acompanhamentoId);

    @Query("{ 'aluno_id': ?0, 'deleted': false }")
    List<PlanoAcao> findByAcompanhamento_Aluno_Id(UUID alunoId);
}
