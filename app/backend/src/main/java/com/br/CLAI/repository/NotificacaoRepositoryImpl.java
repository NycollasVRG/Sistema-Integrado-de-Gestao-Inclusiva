package com.br.CLAI.repository;

import com.br.CLAI.domain.Notificacao;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

public class NotificacaoRepositoryImpl implements NotificacaoRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    public NotificacaoRepositoryImpl(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public List<Notificacao> buscarRelacionadasAoEstudante(
            UUID alunoId,
            Collection<String> linksReferencia,
            String alunoIdTexto,
            String matricula
    ) {
        List<Criteria> fallbackSemAlunoId = new ArrayList<>();

        if (linksReferencia != null && !linksReferencia.isEmpty()) {
            List<Pattern> linkPatterns = linksReferencia.stream()
                    .filter(l -> l != null && !l.isBlank())
                    .map(l -> Pattern.compile("^" + Pattern.quote(l.trim()) + "$", Pattern.CASE_INSENSITIVE))
                    .toList();
            if (!linkPatterns.isEmpty()) {
                fallbackSemAlunoId.add(Criteria.where("link_referencia").in(linkPatterns));
            }
        }

        if (alunoIdTexto != null && !alunoIdTexto.isBlank()) {
            fallbackSemAlunoId.add(Criteria.where("link_referencia").regex(Pattern.quote(alunoIdTexto.trim()), "i"));
        }

        if (matricula != null && !matricula.isBlank()) {
            String matRegex = Pattern.quote(matricula.trim());
            fallbackSemAlunoId.add(Criteria.where("mensagem").regex(matRegex, "i"));
            fallbackSemAlunoId.add(Criteria.where("titulo").regex(matRegex, "i"));
        }

        Criteria matchEstudante;
        if (fallbackSemAlunoId.isEmpty()) {
            matchEstudante = Criteria.where("aluno_id").is(alunoId);
        } else {
            Criteria legadoSemAlunoId = new Criteria().andOperator(
                    Criteria.where("aluno_id").is(null),
                    new Criteria().orOperator(fallbackSemAlunoId.toArray(new Criteria[0]))
            );
            matchEstudante = new Criteria().orOperator(
                    Criteria.where("aluno_id").is(alunoId),
                    legadoSemAlunoId
            );
        }

        Query query = Query.query(new Criteria().andOperator(
                Criteria.where("deleted").is(false),
                matchEstudante
        )).with(Sort.by(Sort.Order.desc("criado_em")));

        return mongoTemplate.find(query, Notificacao.class);
    }
}
