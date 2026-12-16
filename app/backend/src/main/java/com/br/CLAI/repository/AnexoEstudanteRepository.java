package com.br.CLAI.repository;

import com.br.CLAI.domain.AnexoEstudante;
import com.br.CLAI.domain.enums.TipoClassificacaoAnexo;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AnexoEstudanteRepository extends SoftDeleteMongoRepository<AnexoEstudante, UUID> {

    @Query(value = "{ 'aluno_id': ?0, 'deleted': false }", sort = "{ 'criado_em': -1 }")
    List<AnexoEstudante> findByAlunoIdOrderByCriadoEmDesc(UUID alunoId);

    @Query(value = "{ 'aluno_id': ?0, 'classificacao': ?1, 'deleted': false }", sort = "{ 'criado_em': -1 }")
    List<AnexoEstudante> findByAlunoIdAndClassificacaoOrderByCriadoEmDesc(
            UUID alunoId,
            TipoClassificacaoAnexo classificacao
    );
}
