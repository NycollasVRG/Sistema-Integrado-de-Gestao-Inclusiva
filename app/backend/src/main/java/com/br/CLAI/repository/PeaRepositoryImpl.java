package com.br.CLAI.repository;

import com.br.CLAI.domain.Pea;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class PeaRepositoryImpl implements PeaRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    public PeaRepositoryImpl(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public List<Pea> findAllAcessiveisAoUsuario(UUID usuarioId) {
        List<UUID> alunoIds = VinculoQueryHelper.buscarAlunoIdsVinculados(mongoTemplate, usuarioId);
        if (alunoIds.isEmpty()) {
            return Collections.emptyList();
        }
        Query query = Query.query(Criteria.where("aluno_id").in(alunoIds).and("deleted").is(false));
        return mongoTemplate.find(query, Pea.class);
    }
}
