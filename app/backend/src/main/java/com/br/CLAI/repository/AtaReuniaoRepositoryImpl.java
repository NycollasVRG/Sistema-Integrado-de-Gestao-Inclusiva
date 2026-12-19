package com.br.CLAI.repository;

import com.br.CLAI.domain.AtaReuniao;
import com.br.CLAI.domain.enums.StatusAta;
import com.br.CLAI.domain.enums.StatusCompromisso;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.time.LocalDate;
import java.util.List;

public class AtaReuniaoRepositoryImpl implements AtaReuniaoRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    public AtaReuniaoRepositoryImpl(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public List<AtaReuniao> buscarAtasComCompromissosPendentesParaLembrete(LocalDate limite) {
        Criteria compromissoElegivel = Criteria.where("status").is(StatusCompromisso.PENDENTE)
                .and("lembrete_enviado_em").is(null)
                .and("prazo").lte(limite);

        Query query = Query.query(
                Criteria.where("deleted").is(false)
                        .and("status").is(StatusAta.FINALIZADA)
                        .and("compromissos").elemMatch(compromissoElegivel)
        );
        return mongoTemplate.find(query, AtaReuniao.class);
    }
}
