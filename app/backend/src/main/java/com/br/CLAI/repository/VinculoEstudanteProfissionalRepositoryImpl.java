package com.br.CLAI.repository;

import com.br.CLAI.domain.VinculoEstudanteProfissional;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class VinculoEstudanteProfissionalRepositoryImpl implements VinculoEstudanteProfissionalRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    public VinculoEstudanteProfissionalRepositoryImpl(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public List<VinculoEstudanteProfissional> findAllComDetalhes() {
        List<VinculoEstudanteProfissional> lista = new ArrayList<>(
                mongoTemplate.find(Query.query(Criteria.where("deleted").is(false)), VinculoEstudanteProfissional.class)
        );
        lista.sort(Comparator
                .comparing((VinculoEstudanteProfissional v) -> nomeUsuario(v), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(v -> nomeAluno(v), String.CASE_INSENSITIVE_ORDER));
        return lista;
    }

    @Override
    public List<VinculoEstudanteProfissional> findByUsuarioIdOrderByAlunoNomeCompletoAsc(UUID usuarioId) {
        Query query = Query.query(Criteria.where("usuario_id").is(usuarioId).and("deleted").is(false));
        List<VinculoEstudanteProfissional> lista = new ArrayList<>(
                mongoTemplate.find(query, VinculoEstudanteProfissional.class)
        );
        lista.sort(Comparator.comparing(this::nomeAluno, String.CASE_INSENSITIVE_ORDER));
        return lista;
    }

    @Override
    public List<VinculoEstudanteProfissional> findByAlunoIdOrderByUsuarioNomeAsc(UUID alunoId) {
        Query query = Query.query(Criteria.where("aluno_id").is(alunoId).and("deleted").is(false));
        List<VinculoEstudanteProfissional> lista = new ArrayList<>(
                mongoTemplate.find(query, VinculoEstudanteProfissional.class)
        );
        lista.sort(Comparator.comparing(this::nomeUsuario, String.CASE_INSENSITIVE_ORDER));
        return lista;
    }

    @Override
    public List<Object[]> contarVinculosAgrupadosPorUsuario() {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("deleted").is(false)),
                Aggregation.group("usuario_id").count().as("total")
        );
        AggregationResults<Document> results = mongoTemplate.aggregate(
                aggregation, "vinculo_estudante_profissional", Document.class
        );
        List<Object[]> saida = new ArrayList<>();
        for (Document doc : results.getMappedResults()) {
            Object idObj = doc.get("_id");
            UUID usuarioId = idObj instanceof UUID u ? u : null;
            Number totalNum = doc.get("total", Number.class);
            Long total = totalNum != null ? totalNum.longValue() : 0L;
            if (usuarioId != null) {
                saida.add(new Object[]{usuarioId, total});
            }
        }
        return saida;
    }

    @Override
    public List<UUID> findAlunoIdsByUsuarioId(UUID usuarioId) {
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

    private String nomeUsuario(VinculoEstudanteProfissional v) {
        return (v != null && v.getUsuario() != null && v.getUsuario().getNome() != null)
                ? v.getUsuario().getNome().toLowerCase(Locale.ROOT)
                : "";
    }

    private String nomeAluno(VinculoEstudanteProfissional v) {
        return (v != null && v.getAluno() != null && v.getAluno().getNomeCompleto() != null)
                ? v.getAluno().getNomeCompleto().toLowerCase(Locale.ROOT)
                : "";
    }
}
