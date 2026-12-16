package com.br.CLAI.repository;

import com.br.CLAI.domain.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AuditLogRepositoryCustom {

    Page<AuditLog> buscarPaginado(String acao, String entidade, UUID usuarioId, Pageable pageable);

    List<AuditLog> buscarRelacionadosAoEstudante(Collection<UUID> entidadeIds, String alunoIdTexto);
}
