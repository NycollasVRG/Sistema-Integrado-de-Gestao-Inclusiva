import type { NivelRestricao, Role } from './auth';

export interface UsuarioDTO {
  id: string;
  nome: string;
  username: string;
  role: Role;
  nivelRestricao: NivelRestricao;
  autorizacaoSaude: boolean;
  acessoAtivo: boolean;
  tokenVersion: number;
  sistema: boolean;
  criadoEm: string | null;
  atualizadoEm: string | null;
}

export interface UsuarioRequestDTO {
  nome: string;
  senha: string;
  role: Role;
  nivelRestricao: NivelRestricao;
  autorizacaoSaude: boolean;
  acessoAtivo: boolean;
}

export interface UsuarioUpdateDTO {
  nome: string;
  senha?: string | null;
  role: Role;
  nivelRestricao: NivelRestricao;
  autorizacaoSaude: boolean;
  acessoAtivo: boolean;
}

export interface UsuarioStatusRequestDTO {
  acessoAtivo: boolean;
}
