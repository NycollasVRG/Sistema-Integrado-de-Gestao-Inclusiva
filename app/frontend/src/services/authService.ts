import type { SessaoUsuario } from '../types/auth';
import { apiFetch } from './apiClient';
import { lerSessao, salvarSessao } from './authSessao';

/** POST /api/auth/login: autentica e persiste a sessão (JWT + dados de RBAC). */
export async function autenticar(username: string, senha: string): Promise<SessaoUsuario> {
  const res = await apiFetch('/api/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
    body: JSON.stringify({ username: username.trim().toLowerCase(), senha }),
  });
  const dados = (await res.json()) as (Partial<SessaoUsuario> & { id?: string }) | null;
  if (!dados || typeof dados.token !== 'string' || !dados.token.trim()) {
    throw new Error('Não foi possível entrar. Tente novamente.');
  }
  const userId =
    typeof dados.userId === 'string' && dados.userId.trim()
      ? dados.userId.trim()
      : typeof dados.id === 'string' && dados.id.trim()
        ? dados.id.trim()
        : '';
  const role =
    typeof dados.role === 'string' && dados.role.trim()
      ? (dados.role.trim() as SessaoUsuario['role'])
      : null;
  if (!userId || !role) {
    throw new Error('Não foi possível validar o perfil da sessão. Tente novamente.');
  }
  const sessao: SessaoUsuario = {
    token: dados.token,
    tipoToken: dados.tipoToken ?? 'Bearer',
    userId,
    nome: dados.nome ?? '',
    username: dados.username ?? username.trim().toLowerCase(),
    role,
    nivelRestricao: dados.nivelRestricao ?? 'ACESSO_FUNCIONAL',
    autorizacaoSaude: dados.autorizacaoSaude === true,
    tokenVersion: typeof dados.tokenVersion === 'number' ? dados.tokenVersion : 0,
  };
  salvarSessao(sessao);
  return sessao;
}

/**
 * GET /api/auth/me: revalida a sessão armazenada. Se o acesso foi revogado
 * enquanto o navegador estava fechado, o 401 é tratado pelo apiClient (logout global).
 * Retorna a sessão atualizada com os dados vigentes do servidor.
 */
export async function revalidarSessao(): Promise<SessaoUsuario | null> {
  const atual = lerSessao();
  if (!atual) return null;
  const res = await apiFetch('/api/auth/me');
  const me = (await res.json()) as Partial<SessaoUsuario> & { id?: string };
  const atualizada: SessaoUsuario = {
    ...atual,
    userId: me.id ?? atual.userId,
    nome: me.nome ?? atual.nome,
    username: me.username ?? atual.username,
    role: me.role ?? atual.role,
    nivelRestricao: me.nivelRestricao ?? atual.nivelRestricao,
    autorizacaoSaude: me.autorizacaoSaude ?? atual.autorizacaoSaude,
    tokenVersion: me.tokenVersion ?? atual.tokenVersion,
  };
  salvarSessao(atualizada);
  return atualizada;
}
