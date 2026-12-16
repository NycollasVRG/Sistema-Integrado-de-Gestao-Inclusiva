package com.br.CLAI.repository;

import com.br.CLAI.domain.AtaReuniao;

import java.time.LocalDate;
import java.util.List;

public interface AtaReuniaoRepositoryCustom {

    /**
     * Busca atas FINALIZADAS (não deletadas) que possuam ao menos um compromisso embutido
     * PENDENTE, ainda sem lembrete enviado e com prazo menor ou igual a {@code limite} (TA8.3).
     */
    List<AtaReuniao> buscarAtasComCompromissosPendentesParaLembrete(LocalDate limite);
}
