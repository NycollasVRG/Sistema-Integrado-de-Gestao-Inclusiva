package com.br.CLAI.repository;

import com.br.CLAI.domain.AuditLog;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repositório estritamente append-only para {@link AuditLog} (US 06 / TA6.3).
 * Estende {@link Repository} em vez de {@code MongoRepository}/{@code CrudRepository}
 * para NÃO expor nenhum método de deleção ({@code delete}, {@code deleteById}, {@code deleteAll}).
 */
@org.springframework.stereotype.Repository
public interface AuditLogRepository extends Repository<AuditLog, UUID>, AuditLogRepositoryCustom {

    AuditLog save(AuditLog auditLog);

    Optional<AuditLog> findById(UUID id);

    List<AuditLog> findAll();

    List<AuditLog> findAllByOrderByTimestampDesc();

    List<AuditLog> findByUsuarioIdOrderByTimestampDesc(UUID usuarioId);

    List<AuditLog> findByEntidadeIdInOrderByTimestampDesc(Collection<UUID> entidadeIds);

    long count();
}
