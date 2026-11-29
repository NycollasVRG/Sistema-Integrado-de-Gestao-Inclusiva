package com.br.CLAI.dto.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Representa o rendimento de um estudante em uma disciplina do boletim SUAP (US 05 / TA5.2).
 */
public record SuapDisciplinaBoletimDTO(
        UUID disciplinaId,

        @JsonAlias({"disciplina", "nomeDisciplina", "nome"})
        @Size(max = 200, message = "O componente curricular deve ter no máximo 200 caracteres.")
        String componenteCurricular,

        @JsonAlias("disciplinaTeorica")
        Boolean teorica,

        @DecimalMin(value = "0.0", message = "A nota não pode ser negativa.")
        BigDecimal nota,

        @DecimalMin(value = "0.0", inclusive = false, message = "A nota máxima deve ser maior que zero.")
        BigDecimal notaMaxima
) {
    public SuapDisciplinaBoletimDTO(String componenteCurricular, Boolean teorica, BigDecimal nota) {
        this(null, componenteCurricular, teorica, nota, null);
    }
}
