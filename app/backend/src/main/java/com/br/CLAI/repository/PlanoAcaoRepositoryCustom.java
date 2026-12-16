package com.br.CLAI.repository;

import com.br.CLAI.domain.PlanoAcao;

import java.util.List;
import java.util.UUID;

public interface PlanoAcaoRepositoryCustom {

    List<PlanoAcao> findAllAcessiveisAoUsuario(UUID usuarioId);
}
