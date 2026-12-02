import { Eye, Lock, Pencil, Trash2 } from "lucide-react";
import type { TimelineEventDTO, TimelineEventType } from "../types/timeline";
import type { NovoAtendimentoResponseDTO } from "../types/prontuarioAcoes";
import type { AtaReuniaoResponseDTO } from "../types/ata";
import type { EstudoDeCasoResponseDTO, StatusEstudoCaso } from "../types/estudoDeCaso";
import { ROTULO_STATUS_ATA, ROTULO_TIPO_REUNIAO } from "../types/ata";
import {
  MENSAGEM_BLOQUEIO,
  formatarDataAtendimento,
  formatarTempoRestante,
  limiteEdicao,
  motivoBloqueioEdicao,
  rotuloTipoAtendimento,
} from "../utils/atendimento";

const ROTULO_STATUS_ESTUDO: Record<StatusEstudoCaso, string> = {
  ATIVO: "Ativo",
  ENCERRADO: "Encerrado",
  RASCUNHO: "Rascunho",
};

interface TimelineItemProps {
  event: TimelineEventDTO;
  /** Detalhes do estudo de caso quando o evento é `ESTUDO_DE_CASO`. */
  estudo?: EstudoDeCasoResponseDTO;
  onAbrirEstudo?: (estudoId: string) => void;
  onDescartarEstudo?: (estudoId: string) => void;
  onAbrirPei?: () => void;
  onAbrirPea?: (peaId: string) => void;
  /** Detalhes do atendimento (somente para eventos do tipo ATENDIMENTO), quando já carregados. */
  atendimento?: NovoAtendimentoResponseDTO;
  /** Usuário logado e relógio atual, para decidir o estado de edição (TA4.4). */
  userId?: string | null;
  agora: number;
  onVisualizarAtendimento?: (atendimentoId: string) => void;
  /** Habilita o detalhe de eventos RAI/RAE (TA9.2 / TA9.3). */
  onVisualizarRelatorio?: (relatorioId: string) => void;
  /** Detalhes da ata quando o evento é `ATA` (US 08). */
  ata?: AtaReuniaoResponseDTO;
  onVisualizarAta?: (ataId: string) => void;
  onEditarAta?: (ata: AtaReuniaoResponseDTO) => void;
  onDescartarAta?: (ataId: string) => void;
  onEmitirTermoAta?: (ata: AtaReuniaoResponseDTO) => void;
}

function getEventLabel(tipo: TimelineEventType): string {
  switch (tipo) {
    case "ESTUDO_DE_CASO":
      return "Estudo de Caso";
    case "PEI":
      return "PEI";
    case "PEA":
      return "PEA";
    case "ATENDIMENTO":
      return "Atendimento";
    case "RAI":
      return "RAI — Relatório de Acompanhamento Individualizado";
    case "RAE":
      return "RAE — Relatório de Atendimento Educacional";
    case "ATA":
      return "ATA — Ata de Reunião";
    default:
      return "Registro";
  }
}

function formatDateTime(dateTime: string): string {
  try {
    const date = new Date(dateTime);
    return date.toLocaleString("pt-BR", {
      dateStyle: "short",
      timeStyle: "short",
    });
  } catch {
    return dateTime;
  }
}

export function TimelineItem({
  event,
  estudo,
  onAbrirEstudo,
  onDescartarEstudo,
  onAbrirPei,
  onAbrirPea,
  atendimento,
  userId = null,
  agora,
  onVisualizarAtendimento,
  onVisualizarRelatorio,
  ata,
  onVisualizarAta,
  onEditarAta,
  onDescartarAta,
  onEmitirTermoAta,
}: TimelineItemProps) {
  const ehEstudo = event.tipo === "ESTUDO_DE_CASO" && (!!onAbrirEstudo || !!estudo);
  const ehPei = event.tipo === "PEI" && !!onAbrirPei;
  const ehPea = event.tipo === "PEA" && !!onAbrirPea;
  const ehAtendimento = event.tipo === "ATENDIMENTO" && !!onVisualizarAtendimento;
  const ehRelatorio =
    (event.tipo === "RAI" || event.tipo === "RAE") && !!onVisualizarRelatorio;
  const ehAta = event.tipo === "ATA" && !!onVisualizarAta;

  const motivo = atendimento ? motivoBloqueioEdicao(atendimento, userId, agora) : null;
  const limite = atendimento ? limiteEdicao(atendimento) : null;

  return (
    <div className="ml-4 flex-1 min-w-0">
      <div className="bg-gray-50 rounded-lg border border-gray-200 p-4">
        <div className="flex items-center justify-between flex-wrap gap-2">
          <h3 className="text-sm font-medium text-gray-900">
            {getEventLabel(event.tipo)}
            {event.tipo === "ATENDIMENTO" && atendimento && (
              <span className="ml-2 text-xs font-normal text-gray-500">
                {rotuloTipoAtendimento(atendimento.tipoAtendimento)}
              </span>
            )}
          </h3>
          <time
            className="text-xs text-gray-500 whitespace-nowrap"
            dateTime={event.dataCriacao}
          >
            {formatDateTime(event.dataCriacao)}
          </time>
        </div>

        {ehEstudo && (
          <div className="mt-3 space-y-2">
            {estudo && (
              <div className="flex items-center gap-2 flex-wrap">
                <span
                  className={`inline-flex items-center px-2 py-0.5 rounded text-[11px] font-semibold border ${
                    estudo.status === "RASCUNHO"
                      ? "bg-amber-50 text-amber-800 border-amber-200"
                      : estudo.status === "ATIVO"
                        ? "bg-emerald-50 text-emerald-800 border-emerald-200"
                        : "bg-gray-100 text-gray-700 border-gray-200"
                  }`}
                >
                  {ROTULO_STATUS_ESTUDO[estudo.status]}
                </span>
                <span className="text-[11px] font-medium text-gray-500">
                  v{estudo.versao ?? 1}
                </span>
              </div>
            )}
            {estudo?.diagnosticoInicial && (
              <p className="text-xs text-gray-600 line-clamp-2 whitespace-pre-wrap break-words">
                {estudo.diagnosticoInicial}
              </p>
            )}
            <div className="flex items-center gap-3 flex-wrap">
              {onAbrirEstudo && (
                <button
                  type="button"
                  onClick={() => onAbrirEstudo(event.id)}
                  className="inline-flex items-center text-xs font-semibold text-ifpb-teal hover:text-ifpb-tealHover hover:underline cursor-pointer"
                >
                  {estudo?.status === "RASCUNHO" ? (
                    <>
                      <Pencil className="w-3.5 h-3.5 mr-1" />
                      Continuar rascunho
                    </>
                  ) : (
                    <>
                      <Eye className="w-3.5 h-3.5 mr-1" />
                      Ver detalhes
                    </>
                  )}
                </button>
              )}
              {estudo?.status === "RASCUNHO" && onDescartarEstudo && (
                <button
                  type="button"
                  onClick={() => onDescartarEstudo(event.id)}
                  className="inline-flex items-center text-xs font-semibold text-red-700 hover:text-red-900 hover:underline cursor-pointer"
                >
                  <Trash2 className="w-3.5 h-3.5 mr-1" />
                  Descartar rascunho
                </button>
              )}
            </div>
          </div>
        )}

        {ehPei && (
          <div className="mt-3 flex items-center justify-end">
            <button
              type="button"
              onClick={onAbrirPei}
              className="inline-flex items-center text-xs font-semibold text-ifpb-teal hover:text-ifpb-tealHover hover:underline cursor-pointer"
            >
              <Eye className="w-3.5 h-3.5 mr-1" />
              Abrir PEI
            </button>
          </div>
        )}

        {ehPea && (
          <div className="mt-3 flex items-center justify-end">
            <button
              type="button"
              onClick={() => onAbrirPea?.(event.id)}
              className="inline-flex items-center text-xs font-semibold text-ifpb-teal hover:text-ifpb-tealHover hover:underline cursor-pointer"
            >
              <Eye className="w-3.5 h-3.5 mr-1" />
              Abrir PEA
            </button>
          </div>
        )}

        {ehAtendimento && atendimento && (
          <div className="mt-2 space-y-1">
            <p className="text-xs text-gray-600">
              {formatarDataAtendimento(atendimento.dataAtendimento)} &bull; {atendimento.profissionalResponsavel}
            </p>
            <p className="text-xs text-gray-700 line-clamp-2 whitespace-pre-wrap break-words">
              {atendimento.descricao}
            </p>
          </div>
        )}

        {ehRelatorio && (
          <div className="mt-3 flex items-center justify-between flex-wrap gap-2">
            <span className="inline-flex items-center px-2 py-0.5 rounded text-[11px] font-semibold bg-ifpb-tealLight text-ifpb-teal border border-ifpb-teal/20">
              Registro bimestral
            </span>
            <button
              type="button"
              onClick={() => onVisualizarRelatorio?.(event.id)}
              className="inline-flex items-center text-xs font-semibold text-ifpb-teal hover:text-ifpb-tealHover hover:underline cursor-pointer"
            >
              <Eye className="w-3.5 h-3.5 mr-1" />
              Ver detalhes
            </button>
          </div>
        )}

        {ehAta && (
          <div className="mt-3 space-y-2">
            <div className="flex items-center gap-2 flex-wrap">
              {ata && (
                <span className={`inline-flex items-center px-2 py-0.5 rounded text-[11px] font-semibold border ${
                  ata.status === "FINALIZADA"
                    ? "bg-emerald-50 text-emerald-800 border-emerald-200"
                    : "bg-amber-50 text-amber-800 border-amber-200"
                }`}>
                  {ROTULO_STATUS_ATA[ata.status]}
                </span>
              )}
              {ata && (
                <span className="text-[11px] text-gray-500">
                  {ROTULO_TIPO_REUNIAO[ata.tipoReuniao]}
                </span>
              )}
            </div>
            {ata && (
              <p className="text-xs text-gray-600 line-clamp-2 whitespace-pre-wrap break-words">
                {ata.pauta}
              </p>
            )}
            <div className="flex items-center gap-3 flex-wrap">
              <button
                type="button"
                onClick={() => onVisualizarAta?.(event.id)}
                className="inline-flex items-center text-xs font-semibold text-ifpb-teal hover:text-ifpb-tealHover hover:underline cursor-pointer"
              >
                <Eye className="w-3.5 h-3.5 mr-1" />
                Ver detalhes
              </button>
              {ata && ata.status === "RASCUNHO" && onEditarAta && (
                <button
                  type="button"
                  onClick={() => onEditarAta(ata)}
                  className="text-xs font-semibold text-ifpb-teal hover:underline cursor-pointer"
                >
                  Continuar rascunho
                </button>
              )}
              {ata && ata.status === "RASCUNHO" && onDescartarAta && (
                <button
                  type="button"
                  onClick={() => onDescartarAta(ata.id)}
                  className="inline-flex items-center text-xs font-semibold text-red-700 hover:text-red-900 hover:underline cursor-pointer"
                >
                  <Trash2 className="w-3.5 h-3.5 mr-1" />
                  Descartar rascunho
                </button>
              )}
              {ata && ata.status === "FINALIZADA" && onEmitirTermoAta && (
                <button
                  type="button"
                  onClick={() => onEmitirTermoAta(ata)}
                  className="text-xs font-semibold text-ifpb-teal hover:underline cursor-pointer"
                >
                  Emitir Termo Aditivo
                </button>
              )}
            </div>
          </div>
        )}

        {ehAtendimento && (
          <div className="mt-3 flex items-center justify-between flex-wrap gap-2">
            {atendimento ? (
              motivo === null ? (
                <span
                  className="inline-flex items-center px-2 py-0.5 rounded text-[11px] font-semibold bg-emerald-50 text-emerald-800 border border-emerald-200"
                  title="Você é o autor e ainda está dentro da janela de 24h"
                >
                  <Pencil className="w-3 h-3 mr-1" />
                  Editável
                  {limite !== null && ` por mais ${formatarTempoRestante(limite - agora)}`}
                </span>
              ) : (
                <span
                  className="inline-flex items-center px-2 py-0.5 rounded text-[11px] font-semibold bg-gray-100 text-gray-600 border border-gray-200"
                  title={MENSAGEM_BLOQUEIO[motivo]}
                >
                  <Lock className="w-3 h-3 mr-1" />
                  {motivo === "NAO_AUTOR" ? "Edição bloqueada (outro autor)" : "Edição bloqueada (prazo de 24h encerrado)"}
                </span>
              )
            ) : (
              <span />
            )}

            <button
              type="button"
              onClick={() => onVisualizarAtendimento?.(event.id)}
              className="inline-flex items-center text-xs font-semibold text-ifpb-teal hover:text-ifpb-tealHover hover:underline cursor-pointer"
            >
              <Eye className="w-3.5 h-3.5 mr-1" />
              Ver detalhes
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
