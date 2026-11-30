package com.br.CLAI.dto.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/**
 * Representa o boletim e o status acadêmico de um estudante obtidos do SUAP (US 05 / TA5.1 e TA5.2).
 */
public record SuapBoletimDTO(
        UUID alunoId,
        @Size(max = 50, message = "A matrícula deve ter no máximo 50 caracteres.")
        String matricula,
        @Size(max = 100, message = "A unidade deve ter no máximo 100 caracteres.")
        String unidade,
        @Size(max = 100, message = "O curso deve ter no máximo 100 caracteres.")
        String curso,
        @Size(max = 50, message = "A turma deve ter no máximo 50 caracteres.")
        String turma,

        @JsonAlias("retencao")
        Boolean retido,

        @JsonAlias({"iminenciaJubilamento", "jubilamento"})
        Boolean riscoJubilamento,

        @JsonAlias("statusAcademico")
        @Size(max = 100, message = "A situação acadêmica deve ter no máximo 100 caracteres.")
        String situacaoAcademica,

        @Size(max = 100, message = "O boletim não pode exceder 100 disciplinas.")
        List<@Valid SuapDisciplinaBoletimDTO> disciplinas
) {
}
