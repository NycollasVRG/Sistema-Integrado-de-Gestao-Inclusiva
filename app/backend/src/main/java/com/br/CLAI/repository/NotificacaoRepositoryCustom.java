package com.br.CLAI.repository;

import com.br.CLAI.domain.Notificacao;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface NotificacaoRepositoryCustom {

    List<Notificacao> buscarRelacionadasAoEstudante(
            UUID alunoId,
            Collection<String> linksReferencia,
            String alunoIdTexto,
            String matricula
    );
}
