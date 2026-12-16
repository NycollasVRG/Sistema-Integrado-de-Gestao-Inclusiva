package com.br.CLAI.repository;

import com.br.CLAI.domain.Pea;

import java.util.List;
import java.util.UUID;

public interface PeaRepositoryCustom {

    List<Pea> findAllAcessiveisAoUsuario(UUID usuarioId);
}
