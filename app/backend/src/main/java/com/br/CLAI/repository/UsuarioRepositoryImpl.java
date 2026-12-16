package com.br.CLAI.repository;

import com.br.CLAI.domain.Usuario;
import com.mongodb.client.result.UpdateResult;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.LocalDateTime;
import java.util.UUID;

public class UsuarioRepositoryImpl implements UsuarioRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    public UsuarioRepositoryImpl(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public int revogarAcessoPorId(UUID id) {
        Query query = Query.query(Criteria.where("_id").is(id).and("deleted").is(false));
        Update update = new Update()
                .inc("token_version", 1)
                .set("acesso_ativo", false)
                .set("atualizado_em", LocalDateTime.now());
        UpdateResult result = mongoTemplate.updateFirst(query, update, Usuario.class);
        return (int) result.getModifiedCount();
    }
}
