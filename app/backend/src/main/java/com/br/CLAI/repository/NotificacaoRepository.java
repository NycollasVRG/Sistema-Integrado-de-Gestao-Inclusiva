package com.br.CLAI.repository;

import com.br.CLAI.domain.Notificacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface NotificacaoRepository extends JpaRepository<Notificacao, UUID> {

    @Query("""
            SELECT n FROM Notificacao n
            WHERE n.perfilDestinatario = :perfilDestinatario
              AND n.usuarioDestinatarioId IS NULL
              AND n.lida = FALSE
            ORDER BY n.criadoEm DESC
            """)
    List<Notificacao> findByPerfilDestinatarioAndLidaFalseOrderByCriadoEmDesc(
            @Param("perfilDestinatario") String perfilDestinatario
    );

    @Query("""
            SELECT n FROM Notificacao n
            WHERE n.perfilDestinatario = :perfilDestinatario
              AND n.usuarioDestinatarioId IS NULL
            ORDER BY n.criadoEm DESC
            """)
    List<Notificacao> findByPerfilDestinatarioOrderByCriadoEmDesc(
            @Param("perfilDestinatario") String perfilDestinatario
    );

    @Query("""
            SELECT COUNT(n) FROM Notificacao n
            WHERE n.perfilDestinatario = :perfilDestinatario
              AND n.usuarioDestinatarioId IS NULL
              AND n.lida = FALSE
            """)
    long countByPerfilDestinatarioAndLidaFalse(
            @Param("perfilDestinatario") String perfilDestinatario
    );

    List<Notificacao> findByUsuarioDestinatarioIdOrderByCriadoEmDesc(UUID usuarioDestinatarioId);

    List<Notificacao> findByUsuarioDestinatarioIdAndLidaFalseOrderByCriadoEmDesc(UUID usuarioDestinatarioId);

    @Query("""
            SELECT n FROM Notificacao n
            WHERE n.alunoId = :alunoId
               OR (n.alunoId IS NULL AND (
                    (n.linkReferencia IS NOT NULL AND LOWER(n.linkReferencia) IN :linksReferencia)
                    OR (n.linkReferencia IS NOT NULL AND LOWER(n.linkReferencia) LIKE LOWER(CONCAT('%', :alunoIdTexto, '%')))
                    OR (:matricula <> '' AND (LOWER(n.mensagem) LIKE LOWER(CONCAT('%', :matricula, '%'))
                        OR LOWER(n.titulo) LIKE LOWER(CONCAT('%', :matricula, '%'))))
               ))
            ORDER BY n.criadoEm DESC
            """)
    List<Notificacao> buscarRelacionadasAoEstudante(
            @Param("alunoId") UUID alunoId,
            @Param("linksReferencia") java.util.Collection<String> linksReferencia,
            @Param("alunoIdTexto") String alunoIdTexto,
            @Param("matricula") String matricula
    );
}
