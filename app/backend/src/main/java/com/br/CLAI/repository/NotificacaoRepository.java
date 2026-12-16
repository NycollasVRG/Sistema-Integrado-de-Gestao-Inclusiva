package com.br.CLAI.repository;

import com.br.CLAI.domain.Notificacao;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface NotificacaoRepository
        extends SoftDeleteMongoRepository<Notificacao, UUID>, NotificacaoRepositoryCustom {

    @Query(value = "{ 'perfil_destinatario': ?0, 'usuario_destinatario_id': null, 'lida': false, 'deleted': false }", sort = "{ 'criado_em': -1 }")
    List<Notificacao> findByPerfilDestinatarioAndLidaFalseOrderByCriadoEmDesc(String perfilDestinatario);

    @Query(value = "{ 'perfil_destinatario': ?0, 'usuario_destinatario_id': null, 'deleted': false }", sort = "{ 'criado_em': -1 }")
    List<Notificacao> findByPerfilDestinatarioOrderByCriadoEmDesc(String perfilDestinatario);

    @Query(value = "{ 'perfil_destinatario': ?0, 'usuario_destinatario_id': null, 'lida': false, 'deleted': false }", count = true)
    long countByPerfilDestinatarioAndLidaFalse(String perfilDestinatario);

    @Query(value = "{ 'usuario_destinatario_id': ?0, 'deleted': false }", sort = "{ 'criado_em': -1 }")
    List<Notificacao> findByUsuarioDestinatarioIdOrderByCriadoEmDesc(UUID usuarioDestinatarioId);

    @Query(value = "{ 'usuario_destinatario_id': ?0, 'lida': false, 'deleted': false }", sort = "{ 'criado_em': -1 }")
    List<Notificacao> findByUsuarioDestinatarioIdAndLidaFalseOrderByCriadoEmDesc(UUID usuarioDestinatarioId);
}
