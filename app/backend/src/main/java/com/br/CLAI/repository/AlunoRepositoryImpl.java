package com.br.CLAI.repository;

import com.br.CLAI.domain.Aluno;
import com.br.CLAI.util.BuscaTextualUtils;
import com.br.CLAI.util.CpfUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AlunoRepositoryImpl implements AlunoRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    public AlunoRepositoryImpl(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public Page<Aluno> buscarComFiltros(
            String termo,
            String curso,
            String turma,
            String tag,
            Boolean ativo,
            Pageable pageable
    ) {
        return executarBusca(termo, curso, turma, tag, ativo, null, pageable);
    }

    @Override
    public Page<Aluno> buscarComFiltrosPorUsuario(
            String termo,
            String curso,
            String turma,
            String tag,
            Boolean ativo,
            UUID usuarioId,
            Pageable pageable
    ) {
        List<UUID> alunoIds = VinculoQueryHelper.buscarAlunoIdsVinculados(mongoTemplate, usuarioId);
        if (alunoIds.isEmpty()) {
            return Page.empty(pageable);
        }
        return executarBusca(termo, curso, turma, tag, ativo, alunoIds, pageable);
    }

    private Page<Aluno> executarBusca(
            String termo,
            String curso,
            String turma,
            String tag,
            Boolean ativo,
            List<UUID> alunoIdsPermitidos,
            Pageable pageable
    ) {
        List<Criteria> criterios = new ArrayList<>();
        criterios.add(Criteria.where("deleted").is(false));
        criterios.add(Criteria.where("ativo").is(ativo != null ? ativo : Boolean.TRUE));

        if (alunoIdsPermitidos != null) {
            criterios.add(Criteria.where("_id").in(alunoIdsPermitidos));
        }

        String termoRegex = BuscaTextualUtils.normalizarParaRegex(termo);
        if (!termoRegex.isEmpty()) {
            List<Criteria> criteriosTermo = new ArrayList<>();
            criteriosTermo.add(Criteria.where("nome_normalizado").regex(termoRegex));
            criteriosTermo.add(Criteria.where("matricula_normalizada").regex(termoRegex));
            criteriosTermo.add(Criteria.where("cpf").regex(termoRegex));

            String termoTrim = termo != null ? termo.trim() : "";
            if (termoTrim.matches("[\\d.\\-\\s]+")) {
                String cpfDigitos = CpfUtils.normalizar(termoTrim);
                if (cpfDigitos != null && !cpfDigitos.equals(termoTrim)) {
                    criteriosTermo.add(Criteria.where("cpf").regex(java.util.regex.Pattern.quote(cpfDigitos)));
                }
            }
            criterios.add(new Criteria().orOperator(criteriosTermo.toArray(new Criteria[0])));
        }

        String cursoRegex = BuscaTextualUtils.normalizarParaRegex(curso);
        if (!cursoRegex.isEmpty()) {
            criterios.add(Criteria.where("curso_normalizado").regex(cursoRegex));
        }

        String turmaRegex = BuscaTextualUtils.normalizarParaRegex(turma);
        if (!turmaRegex.isEmpty()) {
            criterios.add(Criteria.where("turma_normalizada").regex(turmaRegex));
        }

        String tagRegex = BuscaTextualUtils.normalizarParaRegex(tag);
        if (!tagRegex.isEmpty()) {
            criterios.add(Criteria.where("tags_nomes_normalizados").regex(tagRegex));
        }

        Criteria criteriaFinal = new Criteria().andOperator(criterios.toArray(new Criteria[0]));
        Query countQuery = Query.query(criteriaFinal);
        Query findQuery = Query.query(criteriaFinal).with(pageable);

        List<Aluno> alunos = mongoTemplate.find(findQuery, Aluno.class);
        return PageableExecutionUtils.getPage(
                alunos,
                pageable,
                () -> mongoTemplate.count(countQuery, Aluno.class)
        );
    }
}
