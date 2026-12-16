package com.br.CLAI.repository;

import com.br.CLAI.domain.Indicacao;
import com.br.CLAI.domain.enums.StatusIndicacao;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IndicacaoRepository extends SoftDeleteMongoRepository<Indicacao, UUID> {

    @Query("{ '_id': ?0, 'deleted': false }")
    Optional<Indicacao> findDetalhadaById(UUID id);

    @Query(value = "{ 'aluno_id': ?0, 'deleted': false }", sort = "{ 'criado_em': -1 }")
    List<Indicacao> findByAlunoIdOrderByCriadoEmDesc(UUID alunoId);

    @Query(value = "{ 'status': ?0, 'deleted': false }", sort = "{ 'criado_em': -1 }")
    List<Indicacao> findByStatusOrderByCriadoEmDesc(StatusIndicacao status);

    @Query(value = "{ 'deleted': false }", sort = "{ 'criado_em': -1 }")
    List<Indicacao> findAllByOrderByCriadoEmDesc();

    @Query("{ 'estudo_de_caso_id': ?0, 'deleted': false }")
    List<Indicacao> findByEstudoDeCasoId(UUID estudoDeCasoId);

    @Query(value = "{ 'aluno_id': ?0, 'status': ?1, '_id': { '$ne': ?2 }, 'deleted': false }", exists = true)
    boolean existsByAlunoIdAndStatusAndIdNot(UUID alunoId, StatusIndicacao status, UUID id);
}
