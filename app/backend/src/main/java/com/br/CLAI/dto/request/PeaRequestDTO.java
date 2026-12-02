package com.br.CLAI.dto.request;

import com.br.CLAI.validation.DataAnoValido;
import com.br.CLAI.validation.PeriodoLetivoValido;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record PeaRequestDTO(
        @NotNull(message = "O ID do acompanhamento é obrigatório")
        UUID acompanhamentoId,

        UUID peiId,

        UUID disciplinaId,

        @Size(max = 200, message = "O componente curricular deve ter no máximo 200 caracteres")
        String componenteCurricular,

        @Size(max = 30, message = "O semestre/ano deve ter no máximo 30 caracteres")
        @PeriodoLetivoValido(message = "Informe o semestre/ano no formato AAAA.1 ou AAAA.2 (ex.: 2026.1)")
        String semestreAno,

        @Size(max = 255, message = "O nome do docente deve ter no máximo 255 caracteres")
        String docente,

        @NotBlank(message = "O objetivo geral é obrigatório")
        String objetivoGeral,

        String objetivosEspecificos,

        String conteudosProgramaticos,

        @NotBlank(message = "A metodologia é obrigatória")
        String metodologia,

        @NotBlank(message = "A avaliação é obrigatória")
        String avaliacao,

        String bibliografiaBasica,

        String bibliografiaComplementar,

        @Size(max = 255, message = "A assinatura do docente deve ter no máximo 255 caracteres")
        String assinaturaDocente,

        @DataAnoValido(message = "A data de assinatura deve possuir um ano válido de 4 dígitos (entre 1900 e 2100)")
        LocalDate dataAssinatura
) {
    public PeaRequestDTO(
            UUID acompanhamentoId,
            UUID disciplinaId,
            String objetivoGeral,
            String metodologia,
            String avaliacao) {
        this(
                acompanhamentoId, null, disciplinaId, null, null, null,
                objetivoGeral, null, null, metodologia, avaliacao, null, null, null, null
        );
    }

    public PeaRequestDTO(
            UUID acompanhamentoId,
            UUID peiId,
            UUID disciplinaId,
            String componenteCurricular,
            String semestreAno,
            String docente,
            String objetivoGeral,
            String objetivosEspecificos,
            String conteudosProgramaticos,
            String metodologia,
            String avaliacao,
            String bibliografiaBasica,
            String bibliografiaComplementar) {
        this(
                acompanhamentoId, peiId, disciplinaId, componenteCurricular, semestreAno, docente,
                objetivoGeral, objetivosEspecificos, conteudosProgramaticos, metodologia, avaliacao,
                bibliografiaBasica, bibliografiaComplementar, null, null
        );
    }
}
