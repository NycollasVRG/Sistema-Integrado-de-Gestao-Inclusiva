package com.br.CLAI.repository;

import com.br.CLAI.domain.AtaReuniao;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AtaReuniaoRepository extends SoftDeleteMongoRepository<AtaReuniao, UUID>, AtaReuniaoRepositoryCustom {

    @Query("{ 'aluno_id': ?0, 'deleted': false }")
    List<AtaReuniao> findByAlunoId(UUID alunoId);
}
