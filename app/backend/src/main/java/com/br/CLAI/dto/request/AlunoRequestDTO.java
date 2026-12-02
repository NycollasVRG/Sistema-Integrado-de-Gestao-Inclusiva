package com.br.CLAI.dto.request;

import com.br.CLAI.domain.enums.StatusAluno;
import com.br.CLAI.validation.CpfValido;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/** Payload de criação (POST) e atualização (PUT) de aluno. */
public record AlunoRequestDTO(

        @NotBlank(message = "O nome completo é obrigatório")
        @Size(max = 255, message = "O nome completo deve ter no máximo 255 caracteres")
        String nomeCompleto,

        @NotBlank(message = "A matrícula é obrigatória")
        @Size(max = 50, message = "A matrícula deve ter no máximo 50 caracteres")
        String matricula,

        @NotBlank(message = "O CPF do aluno é obrigatório")
        @CpfValido(message = "Informe um CPF válido")
        String cpf,

        @NotBlank(message = "O curso é obrigatório")
        @Size(max = 100, message = "O curso deve ter no máximo 100 caracteres")
        String curso,

        @NotBlank(message = "A turma é obrigatória")
        @Size(max = 50, message = "A turma deve ter no máximo 50 caracteres")
        String turma,

        @NotNull(message = "O status é obrigatório")
        StatusAluno status,

        @NotEmpty(message = "Informe ao menos uma tag de deficiência")
        List<@NotNull(message = "O ID da tag não pode ser nulo") UUID> tagsDificuldadeIds,

        @Size(max = 1000, message = "A URL da foto deve ter no máximo 1000 caracteres")
        @Pattern(
                regexp = "^(\\s*|https?://.+|/.+)$",
                message = "A URL da foto deve começar com http://, https:// ou /"
        )
        String fotoUrl
) {
    public AlunoRequestDTO(
            String nomeCompleto,
            String matricula,
            String cpf,
            String curso,
            String turma,
            StatusAluno status,
            List<UUID> tagsDificuldadeIds
    ) {
        this(nomeCompleto, matricula, cpf, curso, turma, status, tagsDificuldadeIds, null);
    }
}
