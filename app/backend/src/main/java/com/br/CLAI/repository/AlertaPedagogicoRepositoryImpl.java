package com.br.CLAI.repository;

import com.br.CLAI.domain.AlertaPedagogico;
import com.br.CLAI.domain.enums.SeveridadeAlerta;
import com.br.CLAI.util.BuscaTextualUtils;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AlertaPedagogicoRepositoryImpl implements AlertaPedagogicoRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    public AlertaPedagogicoRepositoryImpl(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public List<AlertaPedagogico> buscarComFiltros(
            String unidade,
            String curso,
            String turma,
            Boolean tratado,
            SeveridadeAlerta severidade,
            UUID alunoId
    ) {
        List<Criteria> criterios = new ArrayList<>();
        criterios.add(Criteria.where("deleted").is(false));

        if (tratado != null) {
            criterios.add(Criteria.where("tratado").is(tratado));
        }
        if (severidade != null) {
            criterios.add(Criteria.where("severidade").is(severidade));
        }
        if (alunoId != null) {
            criterios.add(Criteria.where("aluno_id").is(alunoId));
        }

        String unidadeRegex = BuscaTextualUtils.normalizarParaRegex(unidade);
        if (!unidadeRegex.isEmpty()) {
            criterios.add(Criteria.where("unidade_normalizada").regex(unidadeRegex));
        }

        String cursoRegex = BuscaTextualUtils.normalizarParaRegex(curso);
        if (!cursoRegex.isEmpty()) {
            criterios.add(Criteria.where("curso_normalizado").regex(cursoRegex));
        }

        String turmaRegex = BuscaTextualUtils.normalizarParaRegex(turma);
        if (!turmaRegex.isEmpty()) {
            criterios.add(Criteria.where("turma_normalizada").regex(turmaRegex));
        }

        Query query = Query.query(new Criteria().andOperator(criterios.toArray(new Criteria[0])))
                .with(Sort.by(Sort.Order.desc("criado_em"), Sort.Order.desc("_id")));

        return mongoTemplate.find(query, AlertaPedagogico.class);
    }
}
