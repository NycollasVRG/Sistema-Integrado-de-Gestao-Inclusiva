import { apiFetch } from './apiClient';
import type { Role } from '../types/auth';
import type {
  CriarVinculoRequestDTO,
  ProfissionalVinculoDTO,
  SincronizarVinculosRequestDTO,
  VinculoEstudanteDTO,
} from '../types/vinculo';

export interface FiltroProfissionaisParams {
  role?: Role;
  busca?: string;
  apenasAtivos?: boolean;
}

export interface FiltroVinculosParams {
  usuarioId?: string;
  alunoId?: string;
  cargoId?: string;
  role?: Role;
}

export const VinculoService = {
  async listarProfissionais(
    filtros?: FiltroProfissionaisParams,
    signal?: AbortSignal,
  ): Promise<ProfissionalVinculoDTO[]> {
    const params = new URLSearchParams();
    if (filtros?.role) params.set('role', filtros.role);
    if (filtros?.busca && filtros.busca.trim()) params.set('busca', filtros.busca.trim());
    if (filtros?.apenasAtivos !== undefined) {
      params.set('apenasAtivos', String(filtros.apenasAtivos));
    }
    const query = params.toString();
    const res = await apiFetch(
      query ? `/api/vinculos/profissionais?${query}` : '/api/vinculos/profissionais',
      { signal },
    );
    return (await res.json()) as ProfissionalVinculoDTO[];
  },

  async listar(
    filtros?: FiltroVinculosParams,
    signal?: AbortSignal,
  ): Promise<VinculoEstudanteDTO[]> {
    const params = new URLSearchParams();
    if (filtros?.usuarioId) params.set('usuarioId', filtros.usuarioId);
    if (filtros?.alunoId) params.set('alunoId', filtros.alunoId);
    if (filtros?.cargoId) params.set('cargoId', filtros.cargoId);
    if (filtros?.role) params.set('role', filtros.role);
    const query = params.toString();
    const res = await apiFetch(query ? `/api/vinculos?${query}` : '/api/vinculos', { signal });
    return (await res.json()) as VinculoEstudanteDTO[];
  },

  async listarPorProfissional(
    usuarioId: string,
    signal?: AbortSignal,
  ): Promise<VinculoEstudanteDTO[]> {
    const res = await apiFetch(
      `/api/vinculos/profissionais/${encodeURIComponent(usuarioId)}`,
      { signal },
    );
    return (await res.json()) as VinculoEstudanteDTO[];
  },

  async listarPorEstudante(
    alunoId: string,
    signal?: AbortSignal,
  ): Promise<VinculoEstudanteDTO[]> {
    const res = await apiFetch(
      `/api/vinculos/estudantes/${encodeURIComponent(alunoId)}`,
      { signal },
    );
    return (await res.json()) as VinculoEstudanteDTO[];
  },

  async vincular(payload: CriarVinculoRequestDTO): Promise<VinculoEstudanteDTO> {
    const res = await apiFetch('/api/vinculos', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    });
    return (await res.json()) as VinculoEstudanteDTO;
  },

  async sincronizarEstudantes(
    usuarioId: string,
    payload: SincronizarVinculosRequestDTO,
  ): Promise<VinculoEstudanteDTO[]> {
    const res = await apiFetch(
      `/api/vinculos/profissionais/${encodeURIComponent(usuarioId)}/estudantes`,
      {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
      },
    );
    return (await res.json()) as VinculoEstudanteDTO[];
  },

  async desvincular(vinculoId: string): Promise<void> {
    await apiFetch(`/api/vinculos/${encodeURIComponent(vinculoId)}`, {
      method: 'DELETE',
    });
  },
};
