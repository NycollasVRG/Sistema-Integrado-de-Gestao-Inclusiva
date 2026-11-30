import { apiFetch } from './apiClient';
import type {
  UsuarioDTO,
  UsuarioRequestDTO,
  UsuarioStatusRequestDTO,
  UsuarioUpdateDTO,
} from '../types/usuario';

export interface FiltroUsuariosParams {
  apenasAtivos?: boolean;
  busca?: string;
}

const JSON_HEADERS = {
  'Content-Type': 'application/json',
  Accept: 'application/json',
};

export const UsuarioService = {
  async listar(filtros?: FiltroUsuariosParams, signal?: AbortSignal): Promise<UsuarioDTO[]> {
    const params = new URLSearchParams();
    if (filtros?.apenasAtivos !== undefined) {
      params.set('apenasAtivos', String(filtros.apenasAtivos));
    }
    if (filtros?.busca && filtros.busca.trim()) {
      params.set('busca', filtros.busca.trim());
    }
    const query = params.toString();
    const res = await apiFetch(query ? `/api/usuarios?${query}` : '/api/usuarios', { signal });
    return (await res.json()) as UsuarioDTO[];
  },

  async buscarPorId(id: string, signal?: AbortSignal): Promise<UsuarioDTO> {
    const res = await apiFetch(`/api/usuarios/${encodeURIComponent(id)}`, { signal });
    return (await res.json()) as UsuarioDTO;
  },

  async criar(payload: UsuarioRequestDTO): Promise<UsuarioDTO> {
    const res = await apiFetch('/api/usuarios', {
      method: 'POST',
      headers: JSON_HEADERS,
      body: JSON.stringify(payload),
    });
    return (await res.json()) as UsuarioDTO;
  },

  async atualizar(id: string, payload: UsuarioUpdateDTO): Promise<UsuarioDTO> {
    const res = await apiFetch(`/api/usuarios/${encodeURIComponent(id)}`, {
      method: 'PUT',
      headers: JSON_HEADERS,
      body: JSON.stringify(payload),
    });
    return (await res.json()) as UsuarioDTO;
  },

  async alterarStatus(id: string, acessoAtivo: boolean): Promise<UsuarioDTO> {
    const payload: UsuarioStatusRequestDTO = { acessoAtivo };
    const res = await apiFetch(`/api/usuarios/${encodeURIComponent(id)}/status`, {
      method: 'PATCH',
      headers: JSON_HEADERS,
      body: JSON.stringify(payload),
    });
    return (await res.json()) as UsuarioDTO;
  },

  async excluir(id: string): Promise<void> {
    await apiFetch(`/api/usuarios/${encodeURIComponent(id)}`, {
      method: 'DELETE',
    });
  },
};
