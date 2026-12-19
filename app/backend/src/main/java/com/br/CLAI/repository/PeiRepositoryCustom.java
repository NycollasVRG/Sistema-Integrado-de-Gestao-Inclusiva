package com.br.CLAI.repository;

import com.br.CLAI.domain.Pei;

import java.util.List;
import java.util.UUID;

public interface PeiRepositoryCustom {

    List<Pei> findAllAcessiveisAoUsuario(UUID usuarioId);
}
