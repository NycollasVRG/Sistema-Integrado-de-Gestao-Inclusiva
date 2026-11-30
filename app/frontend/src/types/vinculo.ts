import type { NivelRestricao, Role } from './auth';

export type EscopoVinculo = 'SEMPRE' | 'QUANDO_VINCULADO' | 'ACESSO_TOTAL';

export interface ProfissionalVinculoDTO {
  id: string;
  nome: string;
  username: string;
  role: Role;
  nivelRestricao: NivelRestricao;
  acessoAtivo: boolean;
  totalEstudantesVinculados: number;
  escopoVinculo: EscopoVinculo;
}

export interface VinculoEstudanteDTO {
  id: string;
  usuarioId: string;
  usuarioNome: string;
  usuarioUsername: string;
  usuarioRole: Role;
  cargoId: string | null;
  cargoCodigo: string | null;
  cargoNome: string | null;
  alunoId: string;
  alunoNome: string;
  alunoMatricula: string;
  alunoCurso: string | null;
  alunoTurma: string | null;
  observacao: string | null;
  criadoEm: string | null;
  atualizadoEm: string | null;
}

export interface CriarVinculoRequestDTO {
  usuarioId: string;
  alunoId: string;
  cargoId?: string | null;
  observacao?: string | null;
}

export interface SincronizarVinculosRequestDTO {
  alunosIds: string[];
  cargoId?: string | null;
  observacao?: string | null;
}
