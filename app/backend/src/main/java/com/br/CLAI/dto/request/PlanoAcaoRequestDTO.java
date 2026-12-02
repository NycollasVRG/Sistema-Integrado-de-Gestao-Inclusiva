package com.br.CLAI.dto.request;

import com.br.CLAI.validation.DataAnoValido;
import com.br.CLAI.validation.PeriodoLetivoValido;
import com.br.CLAI.validation.TelefoneBrValido;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record PlanoAcaoRequestDTO(
        @NotNull(message = "O ID do acompanhamento é obrigatório")
        UUID acompanhamentoId,

        @Size(max = 30, message = "O período letivo deve ter no máximo 30 caracteres")
        @PeriodoLetivoValido(message = "Informe o período letivo no formato AAAA.1 ou AAAA.2 (ex.: 2026.1)")
        String periodoLetivo,

        @Size(max = 30, message = "O período de ingresso deve ter no máximo 30 caracteres")
        @PeriodoLetivoValido(message = "Informe o período de ingresso no formato AAAA.1 ou AAAA.2 (ex.: 2025.1)")
        String periodoIngresso,

        @DataAnoValido(message = "A data de nascimento deve possuir um ano válido de 4 dígitos (entre 1900 e 2100)")
        @PastOrPresent(message = "A data de nascimento não pode ser uma data futura")
        LocalDate dataNascimento,

        @Size(max = 30, message = "O telefone do estudante deve ter no máximo 30 caracteres")
        @TelefoneBrValido(message = "Informe um telefone brasileiro válido para o estudante, ex.: (83) 99999-0000")
        String telefoneEstudante,

        @Email(message = "O e-mail do estudante deve possuir um formato válido")
        @Size(max = 255, message = "O e-mail do estudante deve ter no máximo 255 caracteres")
        String emailEstudante,

        @Size(max = 255, message = "O nome do responsável deve ter no máximo 255 caracteres")
        String nomeResponsavel,

        @Size(max = 100, message = "O grau de parentesco deve ter no máximo 100 caracteres")
        String grauParentescoResponsavel,

        @Size(max = 30, message = "O telefone do responsável deve ter no máximo 30 caracteres")
        @TelefoneBrValido(message = "Informe um telefone brasileiro válido para o responsável, ex.: (83) 99999-0000")
        String telefoneResponsavel,

        @Email(message = "O e-mail do responsável deve possuir um formato válido")
        @Size(max = 255, message = "O e-mail do responsável deve ter no máximo 255 caracteres")
        String emailResponsavel,

        Boolean possuiComorbidade,
        String comorbidadeDetalhes,

        Boolean usaMedicacaoContinua,
        String medicacaoDetalhes,

        Boolean frequentaServicosApoio,
        String servicosApoioDetalhes,

        Boolean apresentouDocumentosComprobatorios,
        String documentosComprobatoriosDetalhes,

        String identificacaoNecessidadesEspecificas,
        String relatoPercursoEducacional,
        String demandasIdentificadas,
        String propostasIntervencao,

        @Size(max = 255, message = "A assinatura do coordenador deve ter no máximo 255 caracteres")
        String assinaturaCoordenadorClai,

        @DataAnoValido(message = "A data de assinatura deve possuir um ano válido de 4 dígitos (entre 1900 e 2100)")
        LocalDate dataAssinatura
) {
    public PlanoAcaoRequestDTO(
            UUID acompanhamentoId,
            String demandasIdentificadas,
            String propostasIntervencao) {
        this(
                acompanhamentoId,
                null, null, null, null, null,
                null, null, null, null,
                null, null, null, null, null, null, null, null,
                null, null, demandasIdentificadas, propostasIntervencao,
                null, null
        );
    }
}
