package com.br.CLAI.controller;

import com.br.CLAI.dto.response.AuditoriaListaResponseDTO;
import com.br.CLAI.service.AuditoriaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Consulta somente-leitura da trilha de auditoria para o painel administrativo (US 06).
 * <p>
 * Expõe exclusivamente {@code GET /api/admin/auditoria}. Não existe rota de alteração
 * ({@code POST}/{@code PUT}/{@code PATCH}/{@code DELETE}) para {@code sigi.audit_log} (TA6.3).
 */
@RestController
@RequestMapping("/api/admin/auditoria")
@PreAuthorize("hasRole('ADMIN')")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    @Autowired
    public AuditoriaController(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    /** Lista os registros mais recentes, com filtros opcionais e paginação no banco de dados. */
    @GetMapping
    public ResponseEntity<AuditoriaListaResponseDTO> listar(
            @RequestParam(name = "pagina", defaultValue = "0") int pagina,
            @RequestParam(name = "tamanho", defaultValue = "50") int tamanho,
            @RequestParam(name = "acao", required = false) String acao,
            @RequestParam(name = "entidade", required = false) String entidade,
            @RequestParam(name = "usuarioId", required = false) UUID usuarioId
    ) {
        return ResponseEntity.ok(auditoriaService.listarPaginado(pagina, tamanho, acao, entidade, usuarioId));
    }
}
