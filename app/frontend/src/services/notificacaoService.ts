import type { NotificacaoResponseDTO } from '../types/notificacao';
import { apiFetch } from './apiClient';
import { AtaService } from './ataService';

const EVENTO_ATUALIZACAO = 'sigi:notificacoes-atualizadas';

/** Infraestrutura reutilizável de notificações (US 01, US 03, US 08 e US 10). */
export class NotificacaoService {
  private static baseUrl = '/api/notificacoes';

  static async listar(
    perfil = 'COORDENADOR',
    apenasNaoLidas = false,
    signal?: AbortSignal
  ): Promise<NotificacaoResponseDTO[]> {
    const params = new URLSearchParams({
      perfil,
      apenasNaoLidas: String(apenasNaoLidas),
    });
    const res = await apiFetch(`${this.baseUrl}?${params.toString()}`, { signal });
    return (await res.json()) as NotificacaoResponseDTO[];
  }

  /** GET /api/notificacoes/minhas — notificações individuais do usuário autenticado (ex.: lembretes de ata TA8.3). */
  static async listarMinhas(
    apenasNaoLidas = false,
    signal?: AbortSignal
  ): Promise<NotificacaoResponseDTO[]> {
    const params = new URLSearchParams({
      apenasNaoLidas: String(apenasNaoLidas),
    });
    const res = await apiFetch(`${this.baseUrl}/minhas?${params.toString()}`, { signal });
    return (await res.json()) as NotificacaoResponseDTO[];
  }

  /** Combina notificações do perfil do usuário com suas notificações pessoais (/minhas), ordenadas por data desc. */
  static async listarCentral(
    perfil: string,
    apenasNaoLidas = false,
    signal?: AbortSignal
  ): Promise<NotificacaoResponseDTO[]> {
    const [doPerfil, minhas] = await Promise.all([
      this.listar(perfil, apenasNaoLidas, signal),
      this.listarMinhas(apenasNaoLidas, signal),
    ]);
    const mapa = new Map<string, NotificacaoResponseDTO>();
    for (const item of [...doPerfil, ...minhas]) {
      mapa.set(item.id, item);
    }
    return Array.from(mapa.values()).sort((a, b) => b.criadoEm.localeCompare(a.criadoEm));
  }

  static async marcarComoLida(id: string): Promise<NotificacaoResponseDTO> {
    const res = await apiFetch(`${this.baseUrl}/${encodeURIComponent(id)}/ler`, {
      method: 'PATCH',
    });
    return (await res.json()) as NotificacaoResponseDTO;
  }
}

/** Avisa ao cabeçalho que uma notificação foi gerada e a lista deve ser recarregada. */
export function notificarAlteracaoNotificacoes(): void {
  if (typeof window === 'undefined') return;
  window.dispatchEvent(new Event(EVENTO_ATUALIZACAO));
}

export function registrarAlteracaoNotificacoes(listener: () => void): () => void {
  if (typeof window === 'undefined') return () => {};
  window.addEventListener(EVENTO_ATUALIZACAO, listener);
  return () => window.removeEventListener(EVENTO_ATUALIZACAO, listener);
}

/**
 * O back-end devolve um caminho de API no `linkReferencia`. A navegação da SPA
 * precisa da rota de tela correspondente, com o aluno da notificação (TA3.3).
 */
export function rotaPeiDaNotificacao(linkReferencia?: string | null): string | null {
  if (!linkReferencia) return null;
  const match = linkReferencia.match(/\/api\/peis\/aluno\/([0-9a-fA-F-]{36})/);
  return match ? `/estudantes/${match[1]}/pei` : null;
}

export function idAtaDaNotificacao(linkReferencia?: string | null): string | null {
  if (!linkReferencia) return null;
  const match = linkReferencia.match(/\/api\/atas\/([0-9a-fA-F-]{36})/);
  return match ? match[1] : null;
}

export async function resolverRotaNotificacao(
  notificacao: Pick<NotificacaoResponseDTO, 'alunoId' | 'linkReferencia'>,
): Promise<string | null> {
  const rotaPei = rotaPeiDaNotificacao(notificacao.linkReferencia);
  if (rotaPei) return rotaPei;
  if (notificacao.alunoId) return `/estudantes/${notificacao.alunoId}/prontuario`;
  const ataId = idAtaDaNotificacao(notificacao.linkReferencia);
  if (ataId) {
    try {
      const ata = await AtaService.buscarPorId(ataId);
      if (ata?.alunoId) return `/estudantes/${ata.alunoId}/prontuario`;
    } catch {
      return null;
    }
  }
  return null;
}
