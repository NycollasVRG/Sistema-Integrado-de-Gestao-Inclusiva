package com.br.CLAI.persistence;

import com.br.CLAI.config.MongoIntegrationTest;
import com.br.CLAI.domain.Aluno;
import com.br.CLAI.domain.IndicadorReutilizavel;
import com.br.CLAI.domain.enums.StatusAluno;
import com.br.CLAI.dto.response.AlunoResponseDTO;
import com.br.CLAI.repository.AlunoRepository;
import com.br.CLAI.repository.IndicadorReutilizavelRepository;
import com.br.CLAI.service.AlunoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@MongoIntegrationTest
@DisplayName("Integração MongoDB 7: busca incremental e sem acentos nos filtros de alunos")
class AlunoFiltragemMongoIntegrationTest {

    @Autowired
    private AlunoService alunoService;

    @Autowired
    private AlunoRepository alunoRepository;

    @Autowired
    private IndicadorReutilizavelRepository indicadorRepository;

    @Test
    @DisplayName("MongoDB 7 executa busca incremental e sem acento em termo, curso, turma e tag")
    void deveExecutarFiltrosIncrementaisESemAcentosNoMongoReal() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        IndicadorReutilizavel tag = indicadorRepository.save(
                new IndicadorReutilizavel("Deficiência Visual Mongo " + sufixo, "Tag teste")
        );

        Aluno aluno = new Aluno("João Vítor Conceição " + sufixo, "MAT-MG-" + sufixo);
        aluno.setCurso("Informática Biomédica");
        aluno.setTurma("3º Ano B");
        aluno.setStatus(StatusAluno.ATIVO);
        aluno.setAtivo(true);
        aluno.setTagsDificuldade(new LinkedHashSet<>(Set.of(tag)));
        alunoRepository.save(aluno);

        Page<AlunoResponseDTO> page = alunoService.listar(
                "joao vitor",
                "informatica",
                "3º",
                "deficiencia visual mongo " + sufixo,
                true,
                PageRequest.of(0, 10)
        );

        assertEquals(1, page.getTotalElements());
        assertEquals(aluno.getMatricula(), page.getContent().getFirst().matricula());
    }
}
