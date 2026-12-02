import { apiFetch, isAbortError, isProblem } from './apiClient';
import type {
  DadosEstudanteFormulario,
  EstudanteResumo,
  FiltrosEstudantes,
  PaginaEstudantes,
  TagDificuldadeDTO,
} from '../types/gestaoEstudantes';

export class ErroApiAlunos extends Error {
  readonly status: number;
  readonly errors?: Record<string, string>;

  constructor(status: number, mensagem: string, errors?: Record<string, string>) {
    super(mensagem);
    this.name = 'ErroApiAlunos';
    this.status = status;
    this.errors = errors;
  }
}

function normalizarTags(valor: unknown): TagDificuldadeDTO[] {
  if (!Array.isArray(valor)) return [];
  return valor.flatMap((item): TagDificuldadeDTO[] => {
    if (typeof item === 'string') return [{ nome: item }];
    if (typeof item === 'object' && item !== null) {
      const obj = item as Record<string, unknown>;
      if (typeof obj.nome === 'string') {
        return [{ nome: obj.nome, id: typeof obj.id === 'string' ? obj.id : undefined }];
      }
    }
    return [];
  });
}

function normalizarEstudante(valor: unknown): EstudanteResumo {
  if (!valor || typeof valor !== 'object') {
    throw new Error('Não foi possível carregar os dados do estudante.');
  }
  const registro = valor as Record<string, unknown>;
  if (typeof registro.id !== 'string') {
    throw new Error('Não foi possível carregar os dados do estudante.');
  }
  const status = typeof registro.status === 'string' ? registro.status : 'ATIVO';

  // AlunoResponseDTO devolve duas listas paralelas, ordenadas da mesma forma
  // pelo AlunoMapper: tagsDificuldade (nomes) e tagsDificuldadeIds (UUIDs).
  const tags = normalizarTags(
    registro.tagsDificuldade ?? registro.tags ?? registro.tagsDificuldadeNomes,
  );
  const ids = registro.tagsDificuldadeIds;
  if (Array.isArray(ids) && ids.length === tags.length) {
    tags.forEach((tag, indice) => {
      if (typeof ids[indice] === 'string' && ids[indice].trim()) {
        tag.id = ids[indice];
      }
    });
  }

  return {
    id: registro.id,
    nomeCompleto: String(registro.nomeCompleto ?? registro.nome ?? ''),
    matricula: String(registro.matricula ?? ''),
    cpf:
      typeof registro.cpf === 'string' && registro.cpf.trim()
        ? registro.cpf.trim()
        : null,
    curso: String(registro.curso ?? ''),
    turma: String(registro.turma ?? ''),
    fotoUrl:
      typeof registro.fotoUrl === 'string' && registro.fotoUrl.trim()
        ? registro.fotoUrl.trim()
        : null,
    status,
    ativo: typeof registro.ativo === 'boolean' ? registro.ativo : status === 'ATIVO',
    tagsDificuldade: tags,
  };
}

async function requisitar<T>(
  caminho: string,
  opcoes: { method?: 'GET' | 'POST' | 'PUT' | 'DELETE'; body?: unknown; signal?: AbortSignal } = {},
): Promise<T> {
  const init: RequestInit = {
    method: opcoes.method ?? 'GET',
    headers: {
      Accept: 'application/json',
      ...(opcoes.body !== undefined ? { 'Content-Type': 'application/json' } : {}),
    },
    ...(opcoes.body !== undefined ? { body: JSON.stringify(opcoes.body) } : {}),
    signal: opcoes.signal,
  };

  try {
    const resposta = await apiFetch(caminho, init);
    if (resposta.status === 204) return undefined as T;
    return (await resposta.json()) as T;
  } catch (err: unknown) {
    if (isAbortError(err) || opcoes.signal?.aborted) {
      throw err;
    }
    if (isProblem(err)) {
      throw new ErroApiAlunos(err.status, err.detail || err.title || 'Falha na requisição.', err.errors);
    }
    if (err instanceof ErroApiAlunos) throw err;
    const msg = err instanceof Error ? err.message : 'Não foi possível concluir a operação.';
    throw new ErroApiAlunos(-1, msg);
  }
}

export const GestaoEstudantesService = {
  // Catálogo completo de indicadores, independente da página atual de estudantes.
  async listarTags(signal?: AbortSignal): Promise<TagDificuldadeDTO[]> {
    const dados = await requisitar<unknown>('/api/indicadores', { signal });
    if (!Array.isArray(dados)) {
      throw new Error('Não foi possível carregar os indicadores.');
    }
    return dados.map((item): TagDificuldadeDTO => {
      if (!item || typeof item !== 'object') {
        throw new Error('Não foi possível carregar os indicadores.');
      }
      const tag = item as Record<string, unknown>;
      if (typeof tag.id !== 'string' || typeof tag.nome !== 'string') {
        throw new Error('Não foi possível carregar os indicadores.');
      }
      return {
        id: tag.id,
        nome: tag.nome,
        ...(typeof tag.descricao === 'string' ? { descricao: tag.descricao } : {}),
      };
    });
  },

  async listar(filtros: FiltrosEstudantes, signal?: AbortSignal): Promise<PaginaEstudantes> {
    const parametros = new URLSearchParams({
      page: String(filtros.page),
      size: String(filtros.size),
      sort: 'nomeCompleto,asc',
      ativo: String(filtros.ativo),
    });
    if (filtros.termo.trim()) parametros.set('termo', filtros.termo.trim());
    if (filtros.curso.trim()) parametros.set('curso', filtros.curso.trim());
    if (filtros.turma.trim()) parametros.set('turma', filtros.turma.trim());
    if (filtros.tag.trim()) parametros.set('tag', filtros.tag.trim());
    const dados = await requisitar<{
      content: unknown[];
      number: number;
      size: number;
      totalElements: number;
      totalPages: number;
    }>(`/api/alunos?${parametros}`, { signal });
    if (!Array.isArray(dados.content)) {
      throw new Error('Não foi possível carregar a lista de estudantes.');
    }
    return {
      content: dados.content.map(normalizarEstudante),
      number: dados.number,
      size: dados.size,
      totalElements: dados.totalElements,
      totalPages: dados.totalPages,
    };
  },

  async buscarPorId(id: string, signal?: AbortSignal): Promise<EstudanteResumo> {
    const dados = await requisitar<unknown>(`/api/alunos/${encodeURIComponent(id)}`, { signal });
    return normalizarEstudante(dados);
  },

  async criar(dados: DadosEstudanteFormulario): Promise<EstudanteResumo> {
    const payload = {
      ...dados,
      fotoUrl: dados.fotoUrl.trim() || null,
    };
    const resposta = await requisitar<unknown>('/api/alunos', { method: 'POST', body: payload });
    return normalizarEstudante(resposta);
  },

  async atualizar(id: string, dados: DadosEstudanteFormulario): Promise<EstudanteResumo> {
    const payload = {
      ...dados,
      fotoUrl: dados.fotoUrl.trim() || null,
    };
    const resposta = await requisitar<unknown>(`/api/alunos/${encodeURIComponent(id)}`, {
      method: 'PUT', body: payload,
    });
    return normalizarEstudante(resposta);
  },

  async inativar(id: string, status: 'INATIVO' | 'EVADIDO'): Promise<void> {
    const params = new URLSearchParams({ status });
    await requisitar<void>(`/api/alunos/${encodeURIComponent(id)}?${params}`, {
      method: 'DELETE',
    });
  },
};
