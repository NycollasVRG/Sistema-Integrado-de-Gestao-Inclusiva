import { useMemo, useState } from "react";
import { Calendar, ClipboardList, FileBarChart, FileSpreadsheet, FileText, ScrollText, Stethoscope } from "lucide-react";
import type { TimelineEventDTO, TimelineEventType } from "../types/timeline";
import type { NovoAtendimentoResponseDTO } from "../types/prontuarioAcoes";
import type { AtaReuniaoResponseDTO } from "../types/ata";
import type { EstudoDeCasoResponseDTO } from "../types/estudoDeCaso";
import { TimelineItem } from "./TimelineItem";
import { ConfirmModal } from "./ConfirmModal";
import { ModalDetalheAtendimento } from "./ModalDetalheAtendimento";
import { ModalDetalheRai } from "./ModalDetalheRai";
import { useAuth } from "../contexts/AuthContext";
import { useAgora } from "../hooks/useAgora";
import { ehAutor, limiteEdicao } from "../utils/atendimento";

interface TimelineProps {
  events: TimelineEventDTO[];
  loading?: boolean;
  error?: string | null;
  /** Estudos de caso do aluno indexados por id. */
  estudos?: Record<string, EstudoDeCasoResponseDTO>;
  onAbrirEstudo?: (estudoId: string) => void;
  onDescartarEstudoRascunho?: (estudoId: string) => Promise<void>;
  onAbrirPei?: () => void;
  onAbrirPea?: (peaId: string) => void;
  /** Atendimentos do aluno indexados por id (o id do evento ATENDIMENTO é o id do atendimento). */
  atendimentos?: Record<string, NovoAtendimentoResponseDTO>;
  /** Chamado após uma edição bem-sucedida, para o pai atualizar seu cache/exibir aviso. */
  onAtendimentoAtualizado?: (atendimento: NovoAtendimentoResponseDTO) => void;
  /** Detalhes das atas indexados pelo id do evento `ATA` (US 08). */
  atas?: Record<string, AtaReuniaoResponseDTO>;
  /** Abre o detalhe somente leitura da ata a partir da Linha do Tempo. */
  onVisualizarAta?: (ataId: string) => void;
  /** Continua um rascunho de ata (somente usuários com permissão). */
  onEditarAta?: (ata: AtaReuniaoResponseDTO) => void;
  /** Descarta um rascunho de ata (somente usuários com permissão). */
  onDescartarAtaRascunho?: (ataId: string) => Promise<void>;
  /** Atalho para o formulário de Termo Aditivo de uma ata finalizada. */
  onEmitirTermoAta?: (ata: AtaReuniaoResponseDTO) => void;
}

function getEventIcon(tipo: TimelineEventType) {
  const baseClasses = "w-5 h-5 text-ifpb-teal";

  switch (tipo) {
    case "ESTUDO_DE_CASO":
      return <FileText className={baseClasses} aria-hidden="true" />;
    case "PEI":
      return <Calendar className={baseClasses} aria-hidden="true" />;
    case "PEA":
      return <ClipboardList className={baseClasses} aria-hidden="true" />;
    case "ATENDIMENTO":
      return <Stethoscope className={baseClasses} aria-hidden="true" />;
    case "RAI":
      return <FileBarChart className={baseClasses} aria-hidden="true" />;
    case "RAE":
      return <FileSpreadsheet className={baseClasses} aria-hidden="true" />;
    case "ATA":
      return <ScrollText className={baseClasses} aria-hidden="true" />;
    default:
      return <Calendar className={baseClasses} aria-hidden="true" />;
  }
}

export function Timeline({
  events,
  loading = false,
  error = null,
  estudos = {},
  onAbrirEstudo,
  onDescartarEstudoRascunho,
  onAbrirPei,
  onAbrirPea,
  atendimentos = {},
  onAtendimentoAtualizado,
  atas = {},
  onVisualizarAta,
  onEditarAta,
  onDescartarAtaRascunho,
  onEmitirTermoAta,
}: TimelineProps) {
  const { sessao } = useAuth();
  const [rascunhoParaDescartar, setRascunhoParaDescartar] = useState<{
    tipo: "ESTUDO" | "ATA";
    id: string;
  } | null>(null);
  const [descartandoRascunho, setDescartandoRascunho] = useState(false);
  const maiorLimiteEdicao = useMemo(() => {
    const userId = sessao?.userId ?? null;
    if (!userId) return null;
    let maior: number | null = null;
    for (const ev of events) {
      if (ev.tipo !== "ATENDIMENTO") continue;
      const atendimento = atendimentos[ev.id];
      if (!atendimento || !ehAutor(atendimento, userId)) continue;
      const limite = limiteEdicao(atendimento);
      if (limite !== null && (maior === null || limite > maior)) {
        maior = limite;
      }
    }
    return maior;
  }, [events, atendimentos, sessao?.userId]);

  // Reavalia a trava de 24h apenas enquanto houver atendimento autoral dentro da janela de edição.
  const agora = useAgora(60_000, maiorLimiteEdicao);
  const [atendimentoAbertoId, setAtendimentoAbertoId] = useState<string | null>(null);
  const [relatorioAbertoId, setRelatorioAbertoId] = useState<string | null>(null);

  if (loading) {
    return (
      <div className="bg-white rounded-lg shadow-sm border border-gray-200 p-6">
        <h2 className="text-lg font-semibold text-gray-900 mb-4">
          Linha do Tempo
        </h2>
        <div className="flex items-center justify-center py-8">
          <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-ifpb-teal"></div>
          <span className="ml-3 text-sm text-gray-600">
            Carregando linha do tempo...
          </span>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="bg-white rounded-lg shadow-sm border border-gray-200 p-6">
        <h2 className="text-lg font-semibold text-gray-900 mb-4">
          Linha do Tempo
        </h2>
        <div className="bg-red-50 border border-red-200 rounded-md p-4">
          <p className="text-sm text-red-700">
            Erro ao carregar linha do tempo.
            {error && (
              <span className="block mt-1 text-red-600">{error}</span>
            )}
          </p>
        </div>
      </div>
    );
  }

  if (events.length === 0) {
    return (
      <div className="bg-white rounded-lg shadow-sm border border-gray-200 p-6">
        <h2 className="text-lg font-semibold text-gray-900 mb-4">
          Linha do Tempo
        </h2>
        <div className="text-center py-8">
          <Calendar className="mx-auto h-12 w-12 text-gray-400" />
          <h3 className="mt-2 text-sm font-medium text-gray-900">
            Nenhum registro encontrado.
          </h3>
          <p className="mt-1 text-sm text-gray-500">
            Não há registros de acompanhamento para este aluno.
          </p>
        </div>
      </div>
    );
  }

  return (
    <div className="bg-white rounded-lg shadow-sm border border-gray-200 p-6">
      <h2 className="text-lg font-semibold text-gray-900 mb-4">
        Linha do Tempo
      </h2>
      <div className="relative">
        <div className="absolute left-5 top-0 bottom-0 w-0.5 bg-gray-200"></div>
        <ul className="space-y-6">
          {events.map((event) => (
            <li key={event.id} className="relative flex items-start">
              <div className="relative flex items-center justify-center w-10 h-10 bg-ifpb-tealLight rounded-full border-2 border-ifpb-teal/30 z-10">
                {getEventIcon(event.tipo)}
              </div>
              <TimelineItem
                event={event}
                estudo={estudos[event.id]}
                onAbrirEstudo={onAbrirEstudo}
                onDescartarEstudo={
                  onDescartarEstudoRascunho
                    ? (id) => setRascunhoParaDescartar({ tipo: "ESTUDO", id })
                    : undefined
                }
                onAbrirPei={onAbrirPei}
                onAbrirPea={onAbrirPea}
                atendimento={atendimentos[event.id]}
                userId={sessao?.userId ?? null}
                agora={agora}
                onVisualizarAtendimento={setAtendimentoAbertoId}
                onVisualizarRelatorio={setRelatorioAbertoId}
                ata={atas[event.id]}
                onVisualizarAta={onVisualizarAta}
                onEditarAta={onEditarAta}
                onDescartarAta={
                  onDescartarAtaRascunho
                    ? (id) => setRascunhoParaDescartar({ tipo: "ATA", id })
                    : undefined
                }
                onEmitirTermoAta={onEmitirTermoAta}
              />
            </li>
          ))}
        </ul>
      </div>

      {atendimentoAbertoId && (
        <ModalDetalheAtendimento
          key={atendimentoAbertoId}
          atendimentoId={atendimentoAbertoId}
          atendimentoInicial={atendimentos[atendimentoAbertoId]}
          onClose={() => setAtendimentoAbertoId(null)}
          onAtualizado={(a) => onAtendimentoAtualizado?.(a)}
        />
      )}

      {/* TA9.2 / TA9.3: detalhe de RAI/RAE direto da Linha do Tempo */}
      {relatorioAbertoId && (
        <ModalDetalheRai
          key={relatorioAbertoId}
          relatorioId={relatorioAbertoId}
          onClose={() => setRelatorioAbertoId(null)}
        />
      )}

      {rascunhoParaDescartar && (
        <ConfirmModal
          titulo={
            rascunhoParaDescartar.tipo === "ESTUDO"
              ? "Descartar Rascunho de Estudo de Caso?"
              : "Descartar Rascunho de Ata?"
          }
          mensagem={
            rascunhoParaDescartar.tipo === "ESTUDO"
              ? "Tem certeza de que deseja descartar este rascunho de Estudo de Caso? Esta ação não pode ser desfeita."
              : "Tem certeza de que deseja descartar este rascunho de Ata de Reunião? Esta ação não pode ser desfeita."
          }
          textoConfirmar="Descartar Rascunho"
          textoCancelar="Cancelar"
          variante="perigo"
          isLoading={descartandoRascunho}
          onConfirmar={async () => {
            setDescartandoRascunho(true);
            try {
              if (rascunhoParaDescartar.tipo === "ESTUDO") {
                await onDescartarEstudoRascunho?.(rascunhoParaDescartar.id);
              } else {
                await onDescartarAtaRascunho?.(rascunhoParaDescartar.id);
              }
              setRascunhoParaDescartar(null);
            } finally {
              setDescartandoRascunho(false);
            }
          }}
          onCancelar={() => setRascunhoParaDescartar(null)}
        />
      )}
    </div>
  );
}
