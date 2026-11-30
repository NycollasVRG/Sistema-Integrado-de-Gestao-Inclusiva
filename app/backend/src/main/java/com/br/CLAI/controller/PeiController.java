package com.br.CLAI.controller;

import com.br.CLAI.dto.request.AtualizarPermissoesLaudoRequestDTO;
import com.br.CLAI.dto.request.PeiRequestDTO;
import com.br.CLAI.dto.request.PeiUpdateDTO;
import com.br.CLAI.dto.response.PeaResponseDTO;
import com.br.CLAI.dto.response.PeiResponseDTO;
import com.br.CLAI.security.RbacGuard;
import com.br.CLAI.service.PeiService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/peis")
public class PeiController {

    private final PeiService service;
    private final RbacGuard rbacGuard;

    @Autowired
    public PeiController(PeiService service, RbacGuard rbacGuard) {
        this.service = service;
        this.rbacGuard = rbacGuard;
    }

    public PeiController(PeiService service) {
        this(service, new RbacGuard());
    }

    @GetMapping
    public ResponseEntity<List<PeiResponseDTO>> listarTodos() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PeiResponseDTO> buscarPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @GetMapping("/acompanhamento/{acompanhamentoId}")
    public ResponseEntity<List<PeiResponseDTO>> listarPorAcompanhamento(
            @PathVariable UUID acompanhamentoId) {

        return ResponseEntity.ok(service.listarPorAcompanhamento(acompanhamentoId));
    }

    @GetMapping("/aluno/{alunoId}")
    public ResponseEntity<List<PeiResponseDTO>> listarPorAluno(
            @PathVariable UUID alunoId) {

        return ResponseEntity.ok(service.listarPorAluno(alunoId));
    }

    // Anexos sensíveis do PEI restritos ao Coordenador da CLAI ou perfis explicitamente liberados pelo Coordenador
    @GetMapping("/{id}/anexos-sensiveis")
    @PreAuthorize("@rbacGuard.isCoordenador() or this.podeAcessarAnexosDoPei(#id)")
    public ResponseEntity<List<PeaResponseDTO>> listarAnexosSensiveis(
            @PathVariable UUID id) {

        return ResponseEntity.ok(service.listarAnexosSensiveis(id));
    }

    /**
     * Libera ou revoga dinamicamente os cargos autorizados a visualizar os anexos do PEI.
     * Restrito exclusivamente à Coordenação da CLAI (Role.COORDENADOR).
     */
    @PutMapping("/{id}/permissoes-anexos")
    @PreAuthorize("@rbacGuard.isCoordenador()")
    public ResponseEntity<PeiResponseDTO> atualizarPermissoesAnexos(
            @PathVariable UUID id,
            @Valid @RequestBody AtualizarPermissoesLaudoRequestDTO dto,
            @AuthenticationPrincipal Jwt jwtAutenticado) {

        return ResponseEntity.ok(service.atualizarPermissoesAnexos(id, dto.rolesPermitidas(), jwtAutenticado));
    }

    public boolean podeAcessarAnexosDoPei(UUID id) {
        return service != null && service.possuiLiberacaoAnexosParaUsuarioAtual(id);
    }

    @PostMapping
    @PreAuthorize("@rbacGuard.temRestricaoModeradaOuSuperior()")
    public ResponseEntity<PeiResponseDTO> criar(
            @Valid @RequestBody PeiRequestDTO dto,
            @AuthenticationPrincipal Jwt jwtAutenticado) {

        UUID usuarioId = rbacGuard.exigirUsuarioAutenticadoId(jwtAutenticado);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.criar(dto, usuarioId));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@rbacGuard.temRestricaoModeradaOuSuperior()")
    public ResponseEntity<PeiResponseDTO> atualizar(
            @PathVariable UUID id,
            @Valid @RequestBody PeiUpdateDTO dto,
            @AuthenticationPrincipal Jwt jwtAutenticado) {

        UUID usuarioId = rbacGuard.exigirUsuarioAutenticadoId(jwtAutenticado);
        return ResponseEntity.ok(service.atualizar(id, dto, usuarioId));
    }

    // TA3.4 - inativação (soft delete): a linha continua no banco.
    @DeleteMapping("/{id}")
    @PreAuthorize("@rbacGuard.temRestricaoModeradaOuSuperior()")
    public ResponseEntity<Void> inativar(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwtAutenticado) {

        UUID usuarioId = rbacGuard.exigirUsuarioAutenticadoId(jwtAutenticado);
        service.inativar(id, usuarioId);

        return ResponseEntity.noContent().build();
    }
}

