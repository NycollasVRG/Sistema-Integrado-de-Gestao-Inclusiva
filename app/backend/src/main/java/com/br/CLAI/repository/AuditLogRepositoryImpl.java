package com.br.CLAI.repository;

import com.br.CLAI.domain.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

public class AuditLogRepositoryImpl implements AuditLogRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    public AuditLogRepositoryImpl(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public Page<AuditLog> buscarPaginado(String acao, String entidade, UUID usuarioId, Pageable pageable) {
        List<Criteria> criterios = new ArrayList<>();

        if (acao != null && !acao.isBlank()) {
            criterios.add(Criteria.where("acao").regex(Pattern.quote(acao.trim()), "i"));
        }
        if (entidade != null && !entidade.isBlank()) {
            criterios.add(Criteria.where("entidade").regex(Pattern.quote(entidade.trim()), "i"));
        }
        if (usuarioId != null) {
            criterios.add(Criteria.where("usuario_id").is(usuarioId));
        }

        Query countQuery = criterios.isEmpty()
                ? new Query()
                : Query.query(new Criteria().andOperator(criterios.toArray(new Criteria[0])));

        Query findQuery = criterios.isEmpty()
                ? new Query()
                : Query.query(new Criteria().andOperator(criterios.toArray(new Criteria[0])));
        findQuery.with(pageable);
        if (pageable == null || pageable.getSort().isUnsorted()) {
            findQuery.with(Sort.by(Sort.Order.desc("timestamp")));
        }

        List<AuditLog> logs = mongoTemplate.find(findQuery, AuditLog.class);
        return PageableExecutionUtils.getPage(
                logs,
                pageable,
                () -> mongoTemplate.count(countQuery, AuditLog.class)
        );
    }

    @Override
    public List<AuditLog> buscarRelacionadosAoEstudante(Collection<UUID> entidadeIds, String alunoIdTexto) {
        List<Criteria> condicoes = new ArrayList<>();

        if (entidadeIds != null && !entidadeIds.isEmpty()) {
            condicoes.add(Criteria.where("entidade_id").in(entidadeIds));
            condicoes.add(Criteria.where("aluno_id").in(entidadeIds));
        }
        if (alunoIdTexto != null && !alunoIdTexto.isBlank()) {
            String regex = Pattern.quote(alunoIdTexto.trim());
            condicoes.add(Criteria.where("endpoint").regex(regex, "i"));
            condicoes.add(Criteria.where("detalhes").regex(regex, "i"));
        }

        if (condicoes.isEmpty()) {
            return List.of();
        }

        Query query = Query.query(new Criteria().orOperator(condicoes.toArray(new Criteria[0])))
                .with(Sort.by(Sort.Order.desc("timestamp")));
        return mongoTemplate.find(query, AuditLog.class);
    }
}
