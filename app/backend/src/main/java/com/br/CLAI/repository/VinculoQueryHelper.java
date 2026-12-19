package com.br.CLAI.repository;

import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class VinculoQueryHelper {

    private VinculoQueryHelper() {
    }

    static List<UUID> buscarAlunoIdsVinculados(MongoTemplate mongoTemplate, UUID usuarioId) {
        Query query = Query.query(Criteria.where("usuario_id").is(usuarioId).and("deleted").is(false));
        query.fields().include("aluno_id");
        List<Document> docs = mongoTemplate.find(query, Document.class, "vinculo_estudante_profissional");
        List<UUID> ids = new ArrayList<>(docs.size());
        for (Document doc : docs) {
            Object alunoIdObj = doc.get("aluno_id");
            if (alunoIdObj instanceof UUID uuid) {
                ids.add(uuid);
            }
        }
        return ids;
    }
}
