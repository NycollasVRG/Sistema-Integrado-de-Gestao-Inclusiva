package com.br.CLAI.controller;

import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.dto.request.SincronizarVinculosRequestDTO;
import com.br.CLAI.dto.request.VinculoEstudanteRequestDTO;
import com.br.CLAI.dto.response.ProfissionalVinculoResponseDTO;
import com.br.CLAI.dto.response.VinculoEstudanteResponseDTO;
import com.br.CLAI.security.RbacGuard;
import com.br.CLAI.service.VinculoEstudanteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Endpoints de gestão de vínculos entre estudantes e profissionais (professores e outros cargos).
 * Acesso restrito exclusivamente ao Coordenador da CLAI ({@code Role.COORDENADOR}).
 */
@RestController
@RequestMapping("/api/vinculos")
@PreAuthorize("@rbacGuard.isCoordenador()")
public class VinculoEstudanteController {

    private final VinculoEstudanteService vinculoService;
    private final RbacGuard rbacGuard;

    public VinculoEstudanteController(VinculoEstudanteService vinculoService, RbacGuard rbacGuard) {
        this.vinculoService = vinculoService;
        this.rbacGuard = rbacGuard;
    }

    @GetMapping("/profissionais")
    public ResponseEntity<List<ProfissionalVinculoResponseDTO>> listarProfissionais(
            @RequestParam(value = "role", required = false) Role role,
            @RequestParam(value = "busca", required = false) String busca,
            @RequestParam(value = "apenasAtivos", required = false) Boolean apenasAtivos
    ) {
        return ResponseEntity.ok(vinculoService.listarProfissionais(role, busca, apenasAtivos));
    }

    @GetMapping
    public ResponseEntity<List<VinculoEstudanteResponseDTO>> listar(
            @RequestParam(value = "usuarioId", required = false) UUID usuarioId,
            @RequestParam(value = "alunoId", required = false) UUID alunoId,
            @RequestParam(value = "cargoId", required = false) UUID cargoId,
            @RequestParam(value = "role", required = false) Role role
    ) {
        return ResponseEntity.ok(vinculoService.listar(usuarioId, alunoId, cargoId, role));
    }

    @GetMapping("/profissionais/{usuarioId}")
    public ResponseEntity<List<VinculoEstudanteResponseDTO>> listarPorProfissional(
            @PathVariable UUID usuarioId
    ) {
        return ResponseEntity.ok(vinculoService.listarPorProfissional(usuarioId));
    }

    @GetMapping("/estudantes/{alunoId}")
    public ResponseEntity<List<VinculoEstudanteResponseDTO>> listarPorEstudante(
            @PathVariable UUID alunoId
    ) {
        return ResponseEntity.ok(vinculoService.listarPorEstudante(alunoId));
    }

    @PostMapping
    public ResponseEntity<VinculoEstudanteResponseDTO> vincular(
            @Valid @RequestBody VinculoEstudanteRequestDTO dto,
            @AuthenticationPrincipal Jwt jwtAutenticado
    ) {
        UUID coordenadorId = rbacGuard.exigirUsuarioAutenticadoId(jwtAutenticado);
        VinculoEstudanteResponseDTO criado = vinculoService.vincular(dto, coordenadorId);
        return ResponseEntity.status(HttpStatus.CREATED).body(criado);
    }

    @PutMapping("/profissionais/{usuarioId}/estudantes")
    public ResponseEntity<List<VinculoEstudanteResponseDTO>> sincronizarEstudantes(
            @PathVariable UUID usuarioId,
            @Valid @RequestBody SincronizarVinculosRequestDTO dto,
            @AuthenticationPrincipal Jwt jwtAutenticado
    ) {
        UUID coordenadorId = rbacGuard.exigirUsuarioAutenticadoId(jwtAutenticado);
        return ResponseEntity.ok(
                vinculoService.sincronizarEstudantesDoProfissional(usuarioId, dto, coordenadorId)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desvincular(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwtAutenticado
    ) {
        UUID coordenadorId = rbacGuard.exigirUsuarioAutenticadoId(jwtAutenticado);
        vinculoService.desvincular(id, coordenadorId);
        return ResponseEntity.noContent().build();
    }
}
