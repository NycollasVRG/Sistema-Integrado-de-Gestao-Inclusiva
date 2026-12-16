package com.br.CLAI.repository;

import com.br.CLAI.domain.AlertaPedagogico;
import com.br.CLAI.domain.enums.SeveridadeAlerta;

import java.util.List;
import java.util.UUID;

public interface AlertaPedagogicoRepositoryCustom {

    List<AlertaPedagogico> buscarComFiltros(
            String unidade,
            String curso,
            String turma,
            Boolean tratado,
            SeveridadeAlerta severidade,
            UUID alunoId
    );
}
