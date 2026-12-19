package com.br.CLAI.repository;

import com.br.CLAI.domain.AlertaPedagogico;
import com.br.CLAI.domain.enums.TipoAlertaPedagogico;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AlertaPedagogicoRepository
        extends SoftDeleteMongoRepository<AlertaPedagogico, UUID>, AlertaPedagogicoRepositoryCustom {

    @Query(value = "{ 'aluno_id': ?0, 'deleted': false }", sort = "{ 'criado_em': -1 }")
    List<AlertaPedagogico> findByAluno_IdOrderByCriadoEmDesc(UUID alunoId);

    @Query(value = "{ 'aluno_id': ?0, 'tipo_alerta': ?1, 'descricao': ?2, 'tratado': false, 'deleted': false }", exists = true)
    boolean existsByAluno_IdAndTipoAlertaAndDescricaoAndTratadoFalse(
            UUID alunoId,
            TipoAlertaPedagogico tipoAlerta,
            String descricao
    );
}
