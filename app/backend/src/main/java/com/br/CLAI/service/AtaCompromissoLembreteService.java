package com.br.CLAI.service;

import com.br.CLAI.domain.AtaCompromisso;
import com.br.CLAI.domain.AtaReuniao;
import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.StatusCompromisso;
import com.br.CLAI.repository.AtaReuniaoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Serviço responsável por gerar notificações automáticas de lembrete aos responsáveis designados
 * pelos compromissos embutidos em atas FINALIZADAS próximos do vencimento ou vencidos (TA8.3).
 */
@Service
public class AtaCompromissoLembreteService {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AtaReuniaoRepository ataReuniaoRepository;
    private final NotificacaoService notificacaoService;
    private final Clock clock;
    private final int antecedenciaDias;

    @Autowired
    public AtaCompromissoLembreteService(
            AtaReuniaoRepository ataReuniaoRepository,
            NotificacaoService notificacaoService,
            Clock clock,
            @Value("${sigi.atas.lembrete.antecedencia-dias:3}") int antecedenciaDias) {
        this.ataReuniaoRepository = ataReuniaoRepository;
        this.notificacaoService = notificacaoService;
        this.clock = clock;
        this.antecedenciaDias = Math.max(0, antecedenciaDias);
    }

    /**
     * Varre atas FINALIZADAS com compromissos embutidos pendentes cujo prazo está dentro da janela
     * de antecedência (ou já vencido) e que ainda não receberam lembrete, criando uma notificação
     * individual para o usuário responsável ativo e registrando {@code lembreteEnviadoEm}.
     *
     * @return quantidade de lembretes gerados nesta execução.
     */
    @Transactional
    public int enviarLembretes() {
        LocalDate hoje = LocalDate.now(clock);
        LocalDate limite = hoje.plusDays(antecedenciaDias);
        LocalDateTime agora = LocalDateTime.now(clock);

        List<AtaReuniao> atasCandidatas = ataReuniaoRepository.buscarAtasComCompromissosPendentesParaLembrete(limite);
        int enviados = 0;

        for (AtaReuniao ata : atasCandidatas) {
            if (ata == null || ata.getId() == null || ata.getCompromissos() == null) {
                continue;
            }
            ata.hidratarReferenciasInternas();

            List<AtaCompromisso> elegiveis = new ArrayList<>();
            for (AtaCompromisso c : ata.getCompromissos()) {
                if (isCompromissoElegivel(c, limite)) {
                    elegiveis.add(c);
                }
            }
            elegiveis.sort(Comparator
                    .comparing(AtaCompromisso::getPrazo, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(AtaCompromisso::getCriadoEm, Comparator.nullsLast(Comparator.naturalOrder())));

            boolean ataAlterada = false;
            for (AtaCompromisso compromisso : elegiveis) {
                Usuario responsavel = compromisso.getResponsavel();
                if (responsavel == null || responsavel.getId() == null || !Boolean.TRUE.equals(responsavel.getAcessoAtivo())) {
                    continue;
                }

                String perfilResponsavel = responsavel.getRole() != null
                        ? responsavel.getRole().name()
                        : "CLAI_PSICOPEDAGOGO";

                String titulo = construirTitulo(compromisso.getPrazo(), hoje);
                String mensagem = construirMensagem(ata, compromisso, hoje);
                String linkReferencia = "/api/atas/" + ata.getId();

                notificacaoService.criarNotificacaoParaUsuario(
                        responsavel.getId(),
                        perfilResponsavel,
                        titulo,
                        mensagem,
                        linkReferencia
                );

                compromisso.setLembreteEnviadoEm(agora);
                ataAlterada = true;
                enviados++;
            }

            if (ataAlterada) {
                ataReuniaoRepository.save(ata);
            }
        }

        return enviados;
    }

    private boolean isCompromissoElegivel(AtaCompromisso c, LocalDate limite) {
        return c != null
                && !c.isDeleted()
                && c.getStatus() == StatusCompromisso.PENDENTE
                && c.getLembreteEnviadoEm() == null
                && c.getPrazo() != null
                && !c.getPrazo().isAfter(limite);
    }

    private String construirTitulo(LocalDate prazo, LocalDate hoje) {
        if (prazo.isBefore(hoje)) {
            return "Compromisso de Ata vencido";
        }
        if (prazo.isEqual(hoje)) {
            return "Compromisso de Ata vence hoje";
        }
        return "Lembrete de compromisso de Ata próximo do prazo";
    }

    private String construirMensagem(AtaReuniao ata, AtaCompromisso compromisso, LocalDate hoje) {
        LocalDate prazo = compromisso.getPrazo();
        String dataFormatada = prazo.format(FORMATO_DATA);
        String nomeAluno = (ata != null
                && ata.getAluno() != null
                && ata.getAluno().getNomeCompleto() != null)
                ? ata.getAluno().getNomeCompleto()
                : "estudante vinculado";

        String situacaoPrazo;
        if (prazo.isBefore(hoje)) {
            long diasAtraso = ChronoUnit.DAYS.between(prazo, hoje);
            situacaoPrazo = "venceu há " + diasAtraso + (diasAtraso == 1 ? " dia" : " dias")
                    + " (" + dataFormatada + ")";
        } else if (prazo.isEqual(hoje)) {
            situacaoPrazo = "vence hoje (" + dataFormatada + ")";
        } else {
            long diasRestantes = ChronoUnit.DAYS.between(hoje, prazo);
            situacaoPrazo = "vence em " + diasRestantes + (diasRestantes == 1 ? " dia" : " dias")
                    + " (" + dataFormatada + ")";
        }

        return String.format(
                "O compromisso acordado na ata de reunião do estudante %s %s: %s",
                nomeAluno,
                situacaoPrazo,
                compromisso.getDescricao()
        );
    }
}
