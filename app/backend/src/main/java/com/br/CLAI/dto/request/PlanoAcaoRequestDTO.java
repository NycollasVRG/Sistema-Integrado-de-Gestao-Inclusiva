package com.br.CLAI.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record PlanoAcaoRequestDTO(
        @NotNull(message = "O ID do acompanhamento é obrigatório")
        UUID acompanhamentoId,

        @Size(max = 30, message = "O período letivo deve ter no máximo 30 caracteres")
        String periodoLetivo,

        @Size(max = 30, message = "O período de ingresso deve ter no máximo 30 caracteres")
        String periodoIngresso,

        LocalDate dataNascimento,

        @Size(max = 30, message = "O telefone do estudante deve ter no máximo 30 caracteres")
        String telefoneEstudante,

        @Email(message = "O e-mail do estudante deve possuir um formato válido")
        @Size(max = 255, message = "O e-mail do estudante deve ter no máximo 255 caracteres")
        String emailEstudante,

        @Size(max = 255, message = "O nome do responsável deve ter no máximo 255 caracteres")
        String nomeResponsavel,

        @Size(max = 100, message = "O grau de parentesco deve ter no máximo 100 caracteres")
        String grauParentescoResponsavel,

        @Size(max = 30, message = "O telefone do responsável deve ter no máximo 30 caracteres")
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
