package com.br.CLAI.service;

import com.br.CLAI.domain.AtaReuniao;
import com.br.CLAI.domain.Atendimento;
import com.br.CLAI.domain.EstudoDeCaso;
import com.br.CLAI.domain.Pea;
import com.br.CLAI.domain.Pei;
import com.br.CLAI.domain.Rai;
import com.br.CLAI.domain.enums.TipoAtendimento;
import com.br.CLAI.domain.enums.TipoRelatorio;
import com.br.CLAI.dto.response.TimelineEventDTO;
import com.br.CLAI.repository.AtaReuniaoRepository;
import com.br.CLAI.repository.AtendimentoRepository;
import com.br.CLAI.repository.EstudoDeCasoRepository;
import com.br.CLAI.repository.PeaRepository;
import com.br.CLAI.repository.PeiRepository;
import com.br.CLAI.repository.RaiRepository;
import com.br.CLAI.security.RbacGuard;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TimelineService {

    private final EstudoDeCasoRepository estudoDeCasoRepository;
    private final PeiRepository peiRepository;
    private final PeaRepository peaRepository;
    private final AtendimentoRepository atendimentoRepository;
    private final RaiRepository raiRepository;
    private final AtaReuniaoRepository ataReuniaoRepository;
    private final AcessoEstudanteService acessoEstudanteService;
    private final RbacGuard rbacGuard;

    public TimelineService(
            EstudoDeCasoRepository estudoDeCasoRepository,
            PeiRepository peiRepository,
            PeaRepository peaRepository,
            AtendimentoRepository atendimentoRepository) {
        this(estudoDeCasoRepository, peiRepository, peaRepository, atendimentoRepository, null, null, null, new RbacGuard());
    }

    public TimelineService(
            EstudoDeCasoRepository estudoDeCasoRepository,
            PeiRepository peiRepository,
            PeaRepository peaRepository,
            AtendimentoRepository atendimentoRepository,
            RaiRepository raiRepository) {
        this(estudoDeCasoRepository, peiRepository, peaRepository, atendimentoRepository, raiRepository, null, null, new RbacGuard());
    }

    public TimelineService(
            EstudoDeCasoRepository estudoDeCasoRepository,
            PeiRepository peiRepository,
            PeaRepository peaRepository,
            AtendimentoRepository atendimentoRepository,
            RaiRepository raiRepository,
            AtaReuniaoRepository ataReuniaoRepository) {
        this(estudoDeCasoRepository, peiRepository, peaRepository, atendimentoRepository,
                raiRepository, ataReuniaoRepository, null, new RbacGuard());
    }

    public TimelineService(
            EstudoDeCasoRepository estudoDeCasoRepository,
            PeiRepository peiRepository,
            PeaRepository peaRepository,
            AtendimentoRepository atendimentoRepository,
            RaiRepository raiRepository,
            AtaReuniaoRepository ataReuniaoRepository,
            AcessoEstudanteService acessoEstudanteService) {
        this(estudoDeCasoRepository, peiRepository, peaRepository, atendimentoRepository,
                raiRepository, ataReuniaoRepository, acessoEstudanteService, new RbacGuard());
    }

    @Autowired
    public TimelineService(
            EstudoDeCasoRepository estudoDeCasoRepository,
            PeiRepository peiRepository,
            PeaRepository peaRepository,
            AtendimentoRepository atendimentoRepository,
            RaiRepository raiRepository,
            AtaReuniaoRepository ataReuniaoRepository,
            AcessoEstudanteService acessoEstudanteService,
            RbacGuard rbacGuard) {

        this.estudoDeCasoRepository = estudoDeCasoRepository;
        this.peiRepository = peiRepository;
        this.peaRepository = peaRepository;
        this.atendimentoRepository = atendimentoRepository;
        this.raiRepository = raiRepository;
        this.ataReuniaoRepository = ataReuniaoRepository;
        this.acessoEstudanteService = acessoEstudanteService;
        this.rbacGuard = rbacGuard != null ? rbacGuard : new RbacGuard();
    }

    @Transactional(readOnly = true)
    public List<TimelineEventDTO> buscarPorAluno(UUID alunoId) {
        if (acessoEstudanteService != null) {
            acessoEstudanteService.validarAcessoAoEstudante(alunoId);
        }

        boolean apenasAcessoFuncional = rbacGuard.temApenasAcessoFuncional();
        List<TimelineEventDTO> eventos = new ArrayList<>();

        List<EstudoDeCaso> estudos = estudoDeCasoRepository.findByAlunoId(alunoId);
        for (EstudoDeCaso estudo : estudos) {
            eventos.add(new TimelineEventDTO(estudo.getId(), "ESTUDO_DE_CASO", estudo.getCriadoEm()));
        }

        List<Pei> peis = peiRepository.findByAcompanhamento_Aluno_Id(alunoId);
        for (Pei pei : peis) {
            eventos.add(new TimelineEventDTO(pei.getId(), "PEI", pei.getCriadoEm()));
        }

        List<Pea> peas = peaRepository.findByAcompanhamento_Aluno_Id(alunoId);
        for (Pea pea : peas) {
            eventos.add(new TimelineEventDTO(pea.getId(), "PEA", pea.getCriadoEm()));
        }

        List<Atendimento> atendimentos = atendimentoRepository.findByAlunoId(alunoId);
        for (Atendimento atendimento : atendimentos) {
            if (apenasAcessoFuncional && atendimento.getTipoAtendimento() == TipoAtendimento.PSICOLOGICO) {
                continue;
            }
            eventos.add(new TimelineEventDTO(atendimento.getId(), "ATENDIMENTO", atendimento.getCriadoEm()));
        }

        if (raiRepository != null) {
            List<Rai> rais = raiRepository.findByAlunoId(alunoId);
            for (Rai rai : rais) {
                TipoRelatorio tipo = rai.getTipoRelatorio() != null ? rai.getTipoRelatorio() : TipoRelatorio.RAI;
                eventos.add(new TimelineEventDTO(rai.getId(), tipo.name(), rai.getCriadoEm()));
            }
        }

        if (ataReuniaoRepository != null && !apenasAcessoFuncional) {
            List<AtaReuniao> atas = ataReuniaoRepository.findByAlunoId(alunoId);
            for (AtaReuniao ata : atas) {
                eventos.add(new TimelineEventDTO(ata.getId(), "ATA", ata.getCriadoEm()));
            }
        }

        return OrdenacaoAuditoria.ordenarEventosTimeline(eventos);
    }
}
