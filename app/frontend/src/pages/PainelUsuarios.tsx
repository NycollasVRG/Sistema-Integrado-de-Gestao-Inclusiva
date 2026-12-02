import React, { useCallback, useEffect, useId, useMemo, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertTriangle,
  Briefcase,
  CheckCircle2,
  Edit3,
  HeartPulse,
  KeyRound,
  Lock,
  Plus,
  Power,
  RotateCw,
  Search,
  Shield,
  ShieldCheck,
  Sparkles,
  Trash2,
  Users,
  X,
} from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { UsuarioService } from '../services/usuarioService';
import { toProblem } from '../services/apiClient';
import { ROTULO_ROLE, type NivelRestricao, type Role } from '../types/auth';
import type { UsuarioDTO, UsuarioRequestDTO, UsuarioUpdateDTO } from '../types/usuario';
import { CardAcessoRestrito } from '../components/CardAcessoRestrito';
import { ConfirmModal } from '../components/ConfirmModal';
import { useModalBehavior } from '../hooks/useModalBehavior';
import { formatarCpf, limparCpf, validarCpf } from '../utils/cpf';
import { resumirErrosCampos } from '../utils/mensagensErro';

interface PainelUsuariosProps {
  onNotificar?: (tipo: 'sucesso' | 'erro' | 'alerta', titulo: string, mensagem: string) => void;
}

const ROTULO_NIVEL: Record<NivelRestricao, string> = {
  SUPER_RESTRICAO: 'Super Restrição',
  RESTRICAO_MODERADA: 'Restrição Moderada',
  ACESSO_FUNCIONAL: 'Acesso Funcional',
};

const PERFIS_ADMIN: Role[] = [
  'ADMIN',
  'COORDENADOR',
  'CLAI_PSICOPEDAGOGO',
  'PROFESSOR',
  'ALUNO_APOIADOR',
];

const PERFIS_COORDENADOR: Role[] = [
  'COORDENADOR',
  'CLAI_PSICOPEDAGOGO',
  'PROFESSOR',
  'ALUNO_APOIADOR',
];

function gerarPreviewUsername(nome: string, role: Role): string {
  const nomeNormalizado = nome
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '.')
    .replace(/\.+/g, '.')
    .replace(/^\.|\.$/g, '');
  const roleNormalizado = role.toLowerCase();
  return nomeNormalizado ? `${nomeNormalizado}.${roleNormalizado}` : roleNormalizado;
}

interface ModalFormularioUsuarioProps {
  usuarioEmEdicao: UsuarioDTO | null;
  isAdmin: boolean;
  idUsuarioAtual: string | null;
  salvando: boolean;
  erroFormulario: string | null;
  onFechar: () => void;
  onSalvar: (payload: UsuarioRequestDTO | UsuarioUpdateDTO) => Promise<void>;
}

const ModalFormularioUsuario: React.FC<ModalFormularioUsuarioProps> = ({
  usuarioEmEdicao,
  isAdmin,
  idUsuarioAtual,
  salvando,
  erroFormulario,
  onFechar,
  onSalvar,
}) => {
  const editando = usuarioEmEdicao !== null;
  const ehSistema = Boolean(usuarioEmEdicao?.sistema);

  const [nome, setNome] = useState(usuarioEmEdicao?.nome ?? '');
  const [cpf, setCpf] = useState(formatarCpf(usuarioEmEdicao?.cpf));
  const [senha, setSenha] = useState('');
  const [role, setRole] = useState<Role>(usuarioEmEdicao?.role ?? 'PROFESSOR');
  const usernameExibido = editando
    ? (usuarioEmEdicao?.username ?? '')
    : gerarPreviewUsername(nome, role);
  const [nivelRestricao, setNivelRestricao] = useState<NivelRestricao>(
    usuarioEmEdicao?.nivelRestricao ?? 'ACESSO_FUNCIONAL',
  );
  const [autorizacaoSaude, setAutorizacaoSaude] = useState(
    usuarioEmEdicao?.autorizacaoSaude ?? false,
  );
  const [acessoAtivo, setAcessoAtivo] = useState(usuarioEmEdicao?.acessoAtivo ?? true);
  const [erroLocal, setErroLocal] = useState<string | null>(null);
  const [errosCampos, setErrosCampos] = useState<Record<string, string>>({});
  const tituloId = useId();

  const limparErroCampo = (campo: string) => {
    setErrosCampos((prev) => {
      if (!prev[campo]) return prev;
      const next = { ...prev };
      delete next[campo];
      return next;
    });
  };
  const dialogRef = useRef<HTMLDivElement>(null);

  useModalBehavior({
    isOpen: true,
    isLoading: salvando,
    onClose: onFechar,
    dialogRef,
  });

  const perfisDisponiveis = isAdmin ? PERFIS_ADMIN : PERFIS_COORDENADOR;
  const podeManterSuperRestricao =
    isAdmin || usuarioEmEdicao?.nivelRestricao === 'SUPER_RESTRICAO';
  const podeManterAutorizacaoSaude = isAdmin || usuarioEmEdicao?.autorizacaoSaude === true;
  const niveisDisponiveis = (
    ['SUPER_RESTRICAO', 'RESTRICAO_MODERADA', 'ACESSO_FUNCIONAL'] as NivelRestricao[]
  ).filter(
    (nivel) => nivel !== 'SUPER_RESTRICAO' || podeManterSuperRestricao,
  );
  const statusBloqueado = editando && (ehSistema || usuarioEmEdicao?.id === idUsuarioAtual);

  const handleSubmit = async (evento: React.FormEvent) => {
    evento.preventDefault();
    setErroLocal(null);

    const nomeLimpo = nome.trim();
    const cpfDigitos = limparCpf(cpf);
    const senhaLimpa = senha.trim();
    const novosErros: Record<string, string> = {};

    if (nomeLimpo.length < 2) {
      novosErros.nome = 'Informe um nome com pelo menos 2 caracteres.';
    }
    if (!cpfDigitos) {
      novosErros.cpf = 'O CPF do usuário é obrigatório.';
    } else if (!validarCpf(cpfDigitos)) {
      novosErros.cpf = 'CPF inválido. Informe 11 dígitos com dígitos verificadores corretos.';
    }
    if (!editando && senhaLimpa.length < 8) {
      novosErros.senha = 'A senha inicial deve ter pelo menos 8 caracteres.';
    } else if (editando && senhaLimpa && senhaLimpa.length < 8) {
      novosErros.senha = 'A nova senha deve ter pelo menos 8 caracteres.';
    }
    if (!isAdmin && role === 'ADMIN') {
      novosErros.role = 'Coordenadores não podem atribuir o perfil de administrador.';
    }
    if (!podeManterSuperRestricao && nivelRestricao === 'SUPER_RESTRICAO') {
      novosErros.nivelRestricao = 'Coordenadores não podem conceder o nível Super Restrição.';
    }
    if (!podeManterAutorizacaoSaude && autorizacaoSaude) {
      novosErros.autorizacaoSaude = 'Coordenadores não podem conceder autorização de acesso à saúde.';
    }

    setErrosCampos(novosErros);
    if (Object.keys(novosErros).length > 0) {
      setErroLocal(
        resumirErrosCampos(novosErros, {
          nome: 'Nome completo',
          cpf: 'CPF',
          senha: 'Senha',
          role: 'Perfil de acesso',
          nivelRestricao: 'Nível de restrição',
          autorizacaoSaude: 'Autorização de saúde',
        }),
      );
      return;
    }

    const dadosBase = {
      nome: nomeLimpo,
      cpf: cpfDigitos,
      role,
      nivelRestricao,
      autorizacaoSaude: podeManterAutorizacaoSaude ? autorizacaoSaude : false,
      acessoAtivo: ehSistema ? true : acessoAtivo,
    };

    if (editando) {
      await onSalvar({ ...dadosBase, senha: senhaLimpa || null });
    } else {
      await onSalvar({ ...dadosBase, senha: senhaLimpa });
    }
  };

  const mensagemErro = erroLocal ?? erroFormulario;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby={tituloId}
    >
      <div
        className="fixed inset-0 bg-black/50 backdrop-blur-[1px]"
        onClick={() => {
          if (!salvando) onFechar();
        }}
        aria-hidden="true"
      />

      <div
        ref={dialogRef}
        tabIndex={-1}
        className="relative z-10 w-full max-w-lg rounded-xl bg-white shadow-xl border border-gray-200 overflow-hidden focus:outline-none"
      >
        <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="p-2 rounded-lg bg-ifpb-tealLight text-ifpb-teal">
              <Users className="w-5 h-5" />
            </div>
            <div>
              <h2 id={tituloId} className="text-base font-bold text-gray-900">
                {editando ? 'Editar Usuário' : 'Novo Usuário'}
              </h2>
              <p className="text-xs text-gray-500">
                {ehSistema
                  ? 'Usuário estrutural do sistema: username protegido e acesso sempre ativo.'
                  : isAdmin
                  ? 'Defina identificação, perfil de acesso e permissões LGPD.'
                  : 'Coordenadores não criam administradores nem concedem Super Restrição ou acesso à saúde.'}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onFechar}
            disabled={salvando}
            aria-label="Fechar formulário de usuário"
            className="p-1.5 rounded-lg text-gray-400 hover:text-gray-600 hover:bg-gray-100 cursor-pointer disabled:opacity-50"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4" noValidate>
          {mensagemErro && (
            <div
              role="alert"
              className="p-3 rounded-lg bg-red-50 border border-red-200 text-xs text-red-800 flex items-start gap-2"
            >
              <AlertTriangle className="w-4 h-4 text-red-600 shrink-0 mt-0.5" />
              <span>{mensagemErro}</span>
            </div>
          )}

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label htmlFor="usuario-nome" className="block text-xs font-semibold text-gray-700 mb-1">
                Nome Completo <span className="text-red-500">*</span>
              </label>
              <input
                id="usuario-nome"
                type="text"
                value={nome}
                onChange={(e) => {
                  setNome(e.target.value);
                  limparErroCampo('nome');
                }}
                maxLength={100}
                required
                aria-invalid={!!errosCampos.nome}
                placeholder="Ex.: Maria Aparecida da Silva"
                className={`w-full px-3 py-2 border rounded-lg text-sm focus:outline-none focus:ring-2 ${
                  errosCampos.nome
                    ? 'border-ifpb-red focus:ring-red-200 bg-red-50/30'
                    : 'border-gray-300 focus:ring-ifpb-teal focus:border-ifpb-teal'
                }`}
              />
              {errosCampos.nome && (
                <p className="text-[11px] text-ifpb-red font-semibold mt-1">{errosCampos.nome}</p>
              )}
            </div>

            <div>
              <label htmlFor="usuario-cpf" className="block text-xs font-semibold text-gray-700 mb-1">
                CPF <span className="text-red-500">*</span>
              </label>
              <input
                id="usuario-cpf"
                type="text"
                inputMode="numeric"
                value={cpf}
                onChange={(e) => {
                  setCpf(formatarCpf(e.target.value));
                  limparErroCampo('cpf');
                }}
                maxLength={14}
                required
                aria-invalid={!!errosCampos.cpf}
                placeholder="000.000.000-00"
                className={`w-full px-3 py-2 border rounded-lg text-sm font-mono focus:outline-none focus:ring-2 ${
                  errosCampos.cpf
                    ? 'border-ifpb-red focus:ring-red-200 bg-red-50/30'
                    : 'border-gray-300 focus:ring-ifpb-teal focus:border-ifpb-teal'
                }`}
              />
              {errosCampos.cpf && (
                <p className="text-[11px] text-ifpb-red font-semibold mt-1">{errosCampos.cpf}</p>
              )}
            </div>
          </div>

          <div>
            <label htmlFor="usuario-username" className="block text-xs font-semibold text-gray-700 mb-1">
              Username
            </label>
            <input
              id="usuario-username"
              type="text"
              value={usernameExibido}
              readOnly
              disabled
              className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm bg-gray-100 text-gray-500 cursor-not-allowed"
            />
            <p className="text-[11px] text-gray-500 mt-1">
              {editando
                ? 'O username é definido na criação e permanece fixo após o cadastro.'
                : 'Gerado automaticamente no formato nome.cargo a partir do nome e do perfil de acesso.'}
            </p>
          </div>

          <div>
            <label htmlFor="usuario-senha" className="block text-xs font-semibold text-gray-700 mb-1">
              {editando ? 'Nova Senha (opcional)' : 'Senha Inicial'}{' '}
              {!editando && <span className="text-red-500">*</span>}
            </label>
            <div className="relative">
              <KeyRound className="w-4 h-4 text-gray-400 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                id="usuario-senha"
                type="password"
                value={senha}
                onChange={(e) => {
                  setSenha(e.target.value);
                  limparErroCampo('senha');
                }}
                minLength={8}
                maxLength={100}
                required={!editando}
                aria-invalid={!!errosCampos.senha}
                autoComplete="new-password"
                placeholder={editando ? 'Deixe em branco para manter a senha atual' : 'Mínimo de 8 caracteres'}
                className={`w-full pl-9 pr-3 py-2 border rounded-lg text-sm focus:outline-none focus:ring-2 ${
                  errosCampos.senha
                    ? 'border-ifpb-red focus:ring-red-200 bg-red-50/30'
                    : 'border-gray-300 focus:ring-ifpb-teal focus:border-ifpb-teal'
                }`}
              />
            </div>
            {errosCampos.senha && (
              <p className="text-[11px] text-ifpb-red font-semibold mt-1">{errosCampos.senha}</p>
            )}
            <p className="text-[11px] text-gray-500 mt-1">
              A senha é armazenada com hash e nunca é exibida nas listagens.
              {editando && ' Alterá-la revoga as sessões ativas do usuário.'}
            </p>
          </div>

          <div>
            <label htmlFor="usuario-perfil" className="block text-xs font-semibold text-gray-700 mb-1">
              Perfil de Acesso <span className="text-red-500">*</span>
            </label>
            <select
              id="usuario-perfil"
              value={role}
              onChange={(e) => setRole(e.target.value as Role)}
              className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm bg-white text-gray-800 focus:outline-none focus:ring-2 focus:ring-ifpb-teal focus:border-ifpb-teal"
            >
              {perfisDisponiveis.map((perfil) => (
                <option key={perfil} value={perfil}>
                  {ROTULO_ROLE[perfil] ?? perfil}
                </option>
              ))}
            </select>
            {!isAdmin && (
              <p className="text-[11px] text-gray-500 mt-1">
                O perfil de administrador não pode ser atribuído por coordenadores.
              </p>
            )}
          </div>

          <div>
            <label htmlFor="usuario-nivel" className="block text-xs font-semibold text-gray-700 mb-1">
              Nível de Restrição (LGPD) <span className="text-red-500">*</span>
            </label>
            <select
              id="usuario-nivel"
              value={nivelRestricao}
              onChange={(e) => setNivelRestricao(e.target.value as NivelRestricao)}
              className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm bg-white text-gray-800 focus:outline-none focus:ring-2 focus:ring-ifpb-teal focus:border-ifpb-teal"
            >
              {niveisDisponiveis.map((nivel) => (
                <option key={nivel} value={nivel}>
                  {ROTULO_NIVEL[nivel]}
                </option>
              ))}
            </select>
            {!podeManterSuperRestricao && (
              <p className="text-[11px] text-gray-500 mt-1">
                Super Restrição é concedida somente por administradores.
              </p>
            )}
          </div>

          <div className="space-y-2.5 pt-1">
            <label
              className={`flex items-start gap-2.5 select-none ${
                podeManterAutorizacaoSaude ? 'cursor-pointer' : 'opacity-60 cursor-not-allowed'
              }`}
            >
              <input
                type="checkbox"
                checked={autorizacaoSaude}
                disabled={!podeManterAutorizacaoSaude}
                onChange={(e) => setAutorizacaoSaude(e.target.checked)}
                className="mt-0.5 h-4 w-4 rounded border-gray-300 text-ifpb-teal focus:ring-ifpb-teal"
              />
              <span className="text-xs text-gray-700">
                <strong className="font-semibold text-gray-900">Autorização de acesso à saúde</strong>
                <span className="block text-gray-500">
                  {podeManterAutorizacaoSaude
                    ? 'Permite consultar diagnósticos e laudos com sigilo médico.'
                    : 'Somente administradores podem conceder este acesso.'}
                </span>
              </span>
            </label>

            {editando && (
              <label
                className={`flex items-start gap-2.5 select-none ${
                  statusBloqueado ? 'opacity-60 cursor-not-allowed' : 'cursor-pointer'
                }`}
              >
                <input
                  type="checkbox"
                  checked={ehSistema ? true : acessoAtivo}
                  disabled={statusBloqueado}
                  onChange={(e) => setAcessoAtivo(e.target.checked)}
                  className="mt-0.5 h-4 w-4 rounded border-gray-300 text-ifpb-teal focus:ring-ifpb-teal"
                />
                <span className="text-xs text-gray-700">
                  <strong className="font-semibold text-gray-900">Acesso ativo</strong>
                  <span className="block text-gray-500">
                    {ehSistema
                      ? 'Usuários estruturais permanecem sempre ativos.'
                      : usuarioEmEdicao?.id === idUsuarioAtual
                      ? 'Não é possível revogar o próprio acesso.'
                      : 'Usuários inativos não conseguem entrar no sistema.'}
                  </span>
                </span>
              </label>
            )}
          </div>

          <div className="pt-3 border-t border-gray-100 flex flex-col-reverse sm:flex-row sm:justify-end gap-2.5">
            <button
              type="button"
              onClick={onFechar}
              disabled={salvando}
              className="px-4 py-2 rounded-lg text-xs font-bold border border-gray-300 text-gray-700 bg-white hover:bg-gray-50 cursor-pointer disabled:opacity-50"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={salvando}
              className="inline-flex items-center justify-center gap-1.5 px-5 py-2 rounded-lg text-xs font-bold text-white bg-ifpb-teal hover:bg-ifpb-tealHover shadow-xs cursor-pointer disabled:opacity-60"
            >
              {salvando && <RotateCw className="w-3.5 h-3.5 animate-spin" />}
              {salvando ? 'Salvando...' : editando ? 'Salvar Alterações' : 'Criar Usuário'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

export const PainelUsuarios: React.FC<PainelUsuariosProps> = ({ onNotificar }) => {
  const { sessao, isAdmin, podeGerirUsuarios, podeGerirCargos } = useAuth();
  const idUsuarioAtual = sessao?.userId ?? null;

  const [usuarios, setUsuarios] = useState<UsuarioDTO[]>([]);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState<string | null>(null);
  const [busca, setBusca] = useState('');
  const [filtroPerfil, setFiltroPerfil] = useState<'TODOS' | Role>('TODOS');
  const [filtroStatus, setFiltroStatus] = useState<'TODOS' | 'ATIVOS' | 'INATIVOS'>('TODOS');
  const [feedback, setFeedback] = useState<{ tipo: 'sucesso' | 'erro'; texto: string } | null>(null);

  const [modalAberto, setModalAberto] = useState(false);
  const [usuarioEmEdicao, setUsuarioEmEdicao] = useState<UsuarioDTO | null>(null);
  const [salvando, setSalvando] = useState(false);
  const [erroFormulario, setErroFormulario] = useState<string | null>(null);

  const [usuarioParaExcluir, setUsuarioParaExcluir] = useState<UsuarioDTO | null>(null);
  const [excluindo, setExcluindo] = useState(false);
  const [alternandoStatusId, setAlternandoStatusId] = useState<string | null>(null);

  const carregarUsuarios = useCallback(async (signal?: AbortSignal) => {
    setCarregando(true);
    setErro(null);
    try {
      const lista = await UsuarioService.listar(undefined, signal);
      setUsuarios(lista);
    } catch (falha: unknown) {
      if (signal?.aborted) return;
      const prob = toProblem(falha, 'Erro ao carregar usuários', 'Não foi possível listar os usuários cadastrados.');
      setErro(prob.detail);
    } finally {
      if (!signal?.aborted) setCarregando(false);
    }
  }, []);

  useEffect(() => {
    if (!podeGerirUsuarios) return;
    const controlador = new AbortController();
    UsuarioService.listar(undefined, controlador.signal)
      .then((lista) => {
        if (!controlador.signal.aborted) {
          setUsuarios(lista);
          setErro(null);
        }
      })
      .catch((falha: unknown) => {
        if (controlador.signal.aborted) return;
        const prob = toProblem(falha, 'Erro ao carregar usuários', 'Não foi possível listar os usuários cadastrados.');
        setErro(prob.detail);
      })
      .finally(() => {
        if (!controlador.signal.aborted) setCarregando(false);
      });
    return () => controlador.abort();
  }, [podeGerirUsuarios]);

  const stats = useMemo(() => {
    const total = usuarios.length;
    const ativos = usuarios.filter((u) => u.acessoAtivo).length;
    const estruturais = usuarios.filter((u) => u.sistema).length;
    return { total, ativos, estruturais };
  }, [usuarios]);

  const usuariosFiltrados = useMemo(() => {
    const termo = busca.trim().toLowerCase();
    const termoCpf = limparCpf(termo);
    return usuarios.filter((u) => {
      const atendeBusca =
        !termo ||
        u.nome.toLowerCase().includes(termo) ||
        u.username.toLowerCase().includes(termo) ||
        (Boolean(termoCpf) && Boolean(u.cpf) && limparCpf(u.cpf).includes(termoCpf));

      const atendePerfil = filtroPerfil === 'TODOS' || u.role === filtroPerfil;

      const atendeStatus =
        filtroStatus === 'TODOS' ||
        (filtroStatus === 'ATIVOS' && u.acessoAtivo) ||
        (filtroStatus === 'INATIVOS' && !u.acessoAtivo);

      return atendeBusca && atendePerfil && atendeStatus;
    });
  }, [usuarios, busca, filtroPerfil, filtroStatus]);

  const podeGerenciar = (usuario: UsuarioDTO): boolean => {
    if (!podeGerirUsuarios) return false;
    if (!isAdmin && (usuario.role === 'ADMIN' || usuario.id === idUsuarioAtual)) return false;
    return true;
  };

  const podeRevogarOuExcluir = (usuario: UsuarioDTO): boolean =>
    podeGerenciar(usuario) && !usuario.sistema && usuario.id !== idUsuarioAtual;

  const abrirModalNovo = () => {
    setUsuarioEmEdicao(null);
    setErroFormulario(null);
    setModalAberto(true);
  };

  const abrirModalEdicao = (usuario: UsuarioDTO) => {
    setUsuarioEmEdicao(usuario);
    setErroFormulario(null);
    setModalAberto(true);
  };

  const handleSalvarUsuario = async (payload: UsuarioRequestDTO | UsuarioUpdateDTO) => {
    setSalvando(true);
    setErroFormulario(null);
    setFeedback(null);
    try {
      if (usuarioEmEdicao) {
        const atualizado = await UsuarioService.atualizar(usuarioEmEdicao.id, payload as UsuarioUpdateDTO);
        setUsuarios((prev) => prev.map((u) => (u.id === atualizado.id ? atualizado : u)));
        const msg = `Usuário "${atualizado.nome}" (${atualizado.username}) atualizado com sucesso.`;
        setFeedback({ tipo: 'sucesso', texto: msg });
        onNotificar?.('sucesso', 'Usuário Atualizado', msg);
      } else {
        const criado = await UsuarioService.criar(payload as UsuarioRequestDTO);
        setUsuarios((prev) => [...prev, criado]);
        const msg = `Usuário "${criado.nome}" (${criado.username}) criado com sucesso.`;
        setFeedback({ tipo: 'sucesso', texto: msg });
        onNotificar?.('sucesso', 'Usuário Criado', msg);
      }
      setModalAberto(false);
      setUsuarioEmEdicao(null);
    } catch (falha: unknown) {
      const prob = toProblem(falha, 'Erro ao salvar usuário', 'Não foi possível salvar os dados do usuário.');
      setErroFormulario(prob.detail);
      onNotificar?.('erro', prob.title, prob.detail);
    } finally {
      setSalvando(false);
    }
  };

  const handleAlternarStatus = async (usuario: UsuarioDTO) => {
    setAlternandoStatusId(usuario.id);
    setFeedback(null);
    try {
      const atualizado = await UsuarioService.alterarStatus(usuario.id, !usuario.acessoAtivo);
      setUsuarios((prev) => prev.map((u) => (u.id === atualizado.id ? atualizado : u)));
      const msg = atualizado.acessoAtivo
        ? `Acesso de "${atualizado.nome}" reativado com sucesso.`
        : `Acesso de "${atualizado.nome}" revogado com sucesso.`;
      setFeedback({ tipo: 'sucesso', texto: msg });
      onNotificar?.('sucesso', 'Status Atualizado', msg);
    } catch (falha: unknown) {
      const prob = toProblem(falha, 'Falha ao alterar status', 'Não foi possível alterar o status do usuário.');
      setFeedback({ tipo: 'erro', texto: prob.detail });
      onNotificar?.('erro', prob.title, prob.detail);
    } finally {
      setAlternandoStatusId(null);
    }
  };

  const handleConfirmarExclusao = async () => {
    if (!usuarioParaExcluir) return;
    setExcluindo(true);
    setFeedback(null);
    try {
      await UsuarioService.excluir(usuarioParaExcluir.id);
      setUsuarios((prev) => prev.filter((u) => u.id !== usuarioParaExcluir.id));
      const msg = `Usuário "${usuarioParaExcluir.nome}" (${usuarioParaExcluir.username}) excluído com sucesso.`;
      setFeedback({ tipo: 'sucesso', texto: msg });
      onNotificar?.('sucesso', 'Usuário Excluído', msg);
      setUsuarioParaExcluir(null);
    } catch (falha: unknown) {
      const prob = toProblem(falha, 'Falha ao excluir usuário', 'Não foi possível excluir o usuário selecionado.');
      setFeedback({ tipo: 'erro', texto: prob.detail });
      onNotificar?.('erro', prob.title, prob.detail);
    } finally {
      setExcluindo(false);
    }
  };

  if (!podeGerirUsuarios) {
    return (
      <CardAcessoRestrito mensagem="Esta área é exclusiva para Administradores e Coordenadores da CLAI." />
    );
  }

  return (
    <div className="space-y-6">
      <div className="bg-white border border-gray-200 rounded-xl p-6 shadow-xs flex flex-col md:flex-row md:items-center md:justify-between gap-4">
        <div>
          <div className="flex items-center space-x-2 text-ifpb-teal font-semibold text-xs uppercase tracking-wider">
            <Users className="w-4 h-4" />
            <span>Administração e Coordenação</span>
          </div>
          <h1 className="text-2xl font-bold text-gray-900 mt-1">Gestão de Usuários</h1>
          <p className="text-sm text-gray-600 mt-0.5">
            Cadastre usuários, defina perfis de acesso e mantenha as permissões LGPD atualizadas.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          {podeGerirCargos && (
            <Link
              to="/cargos"
              className="inline-flex items-center gap-2 px-4 py-2 border border-gray-300 rounded-lg text-xs font-semibold text-gray-700 bg-white hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-ifpb-teal transition-colors"
            >
              <Briefcase className="w-3.5 h-3.5 text-ifpb-teal" />
              Gerir Cargos
            </Link>
          )}

          <button
            type="button"
            onClick={() => void carregarUsuarios()}
            disabled={carregando}
            className="inline-flex items-center gap-2 px-4 py-2 border border-gray-300 rounded-lg text-xs font-semibold text-gray-700 hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-ifpb-teal transition-colors cursor-pointer disabled:opacity-50"
          >
            <RotateCw className={`w-3.5 h-3.5 ${carregando ? 'animate-spin' : ''}`} />
            Atualizar Lista
          </button>

          <button
            type="button"
            onClick={abrirModalNovo}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-lg text-xs font-bold text-white bg-ifpb-teal hover:bg-ifpb-tealHover shadow-xs focus:outline-none focus:ring-2 focus:ring-ifpb-teal transition-colors cursor-pointer"
          >
            <Plus className="w-4 h-4" />
            Novo Usuário
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div className="bg-white border border-gray-200 rounded-xl p-5 shadow-xs flex items-center space-x-4">
          <div className="p-3 bg-ifpb-tealLight text-ifpb-teal rounded-lg">
            <Users className="w-6 h-6" />
          </div>
          <div>
            <span className="text-xs text-gray-500 uppercase font-semibold">Total de Usuários</span>
            <p className="text-2xl font-bold text-gray-900">{stats.total}</p>
          </div>
        </div>

        <div className="bg-white border border-gray-200 rounded-xl p-5 shadow-xs flex items-center space-x-4">
          <div className="p-3 bg-emerald-50 text-emerald-700 rounded-lg">
            <CheckCircle2 className="w-6 h-6" />
          </div>
          <div>
            <span className="text-xs text-gray-500 uppercase font-semibold">Acessos Ativos</span>
            <p className="text-2xl font-bold text-emerald-700">{stats.ativos}</p>
          </div>
        </div>

        <div className="bg-white border border-gray-200 rounded-xl p-5 shadow-xs flex items-center space-x-4">
          <div className="p-3 bg-slate-100 text-slate-700 rounded-lg">
            <ShieldCheck className="w-6 h-6" />
          </div>
          <div>
            <span className="text-xs text-gray-500 uppercase font-semibold">Usuários do Sistema</span>
            <p className="text-2xl font-bold text-slate-700">{stats.estruturais}</p>
          </div>
        </div>
      </div>

      {feedback && (
        <div
          role="alert"
          className={`p-4 rounded-xl text-sm flex items-start space-x-3 border ${
            feedback.tipo === 'sucesso'
              ? 'bg-emerald-50 border-emerald-200 text-emerald-900'
              : 'bg-red-50 border-red-200 text-red-900'
          }`}
        >
          {feedback.tipo === 'sucesso' ? (
            <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0 mt-0.5" />
          ) : (
            <AlertTriangle className="w-5 h-5 text-red-600 shrink-0 mt-0.5" />
          )}
          <div className="flex-1">
            <p className="font-semibold">
              {feedback.tipo === 'sucesso' ? 'Operação Concluída' : 'Atenção'}
            </p>
            <p className="text-xs opacity-95 mt-0.5">{feedback.texto}</p>
          </div>
          <button
            type="button"
            onClick={() => setFeedback(null)}
            className="text-gray-400 hover:text-gray-600 text-xs font-bold cursor-pointer"
          >
            Fechar
          </button>
        </div>
      )}

      <div className="bg-white border border-gray-200 rounded-xl p-4 shadow-xs flex flex-col md:flex-row items-center gap-3">
        <div className="relative flex-1 w-full">
          <Search className="w-4 h-4 text-gray-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={busca}
            onChange={(e) => setBusca(e.target.value)}
            placeholder="Buscar por nome, username ou CPF..."
            className="w-full pl-9 pr-4 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-ifpb-teal focus:border-ifpb-teal"
          />
        </div>

        <div className="flex flex-wrap items-center gap-2 w-full md:w-auto">
          <select
            value={filtroPerfil}
            onChange={(e) => setFiltroPerfil(e.target.value as 'TODOS' | Role)}
            aria-label="Filtrar por perfil de acesso"
            className="px-3 py-2 border border-gray-300 rounded-lg text-sm bg-white text-gray-700 focus:outline-none focus:ring-2 focus:ring-ifpb-teal"
          >
            <option value="TODOS">Todos os Perfis</option>
            {PERFIS_ADMIN.map((perfil) => (
              <option key={perfil} value={perfil}>
                {ROTULO_ROLE[perfil] ?? perfil}
              </option>
            ))}
          </select>

          <select
            value={filtroStatus}
            onChange={(e) => setFiltroStatus(e.target.value as 'TODOS' | 'ATIVOS' | 'INATIVOS')}
            aria-label="Filtrar por status"
            className="px-3 py-2 border border-gray-300 rounded-lg text-sm bg-white text-gray-700 focus:outline-none focus:ring-2 focus:ring-ifpb-teal"
          >
            <option value="TODOS">Todos os Status</option>
            <option value="ATIVOS">Apenas Ativos</option>
            <option value="INATIVOS">Apenas Inativos</option>
          </select>
        </div>
      </div>

      <div className="bg-white border border-gray-200 rounded-xl overflow-hidden shadow-xs">
        {carregando && (
          <div className="p-12 text-center text-gray-500 space-y-3">
            <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-ifpb-teal mx-auto" />
            <p className="text-sm">Carregando usuários...</p>
          </div>
        )}

        {erro && !carregando && (
          <div className="p-8 text-center text-red-700 space-y-2">
            <AlertTriangle className="w-8 h-8 text-red-600 mx-auto" />
            <p className="text-sm font-semibold">{erro}</p>
            <button
              type="button"
              onClick={() => void carregarUsuarios()}
              className="mt-2 text-xs text-ifpb-teal font-bold hover:underline cursor-pointer"
            >
              Tentar novamente
            </button>
          </div>
        )}

        {!carregando && !erro && usuariosFiltrados.length === 0 && (
          <div className="p-12 text-center text-gray-500">
            <p className="text-sm">Nenhum usuário encontrado para os critérios informados.</p>
          </div>
        )}

        {!carregando && !erro && usuariosFiltrados.length > 0 && (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm text-gray-600">
              <thead className="bg-gray-50/80 border-b border-gray-200 text-xs uppercase font-bold text-gray-500">
                <tr>
                  <th scope="col" className="px-6 py-3.5">Usuário</th>
                  <th scope="col" className="px-6 py-3.5">Perfil</th>
                  <th scope="col" className="px-6 py-3.5">Nível LGPD</th>
                  <th scope="col" className="px-6 py-3.5">Saúde</th>
                  <th scope="col" className="px-6 py-3.5">Origem</th>
                  <th scope="col" className="px-6 py-3.5">Status</th>
                  <th scope="col" className="px-6 py-3.5 text-right">Ações</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {usuariosFiltrados.map((usuario) => (
                  <tr
                    key={usuario.id}
                    className={`hover:bg-gray-50/60 transition-colors ${
                      !usuario.acessoAtivo ? 'bg-gray-50/80 opacity-80' : ''
                    }`}
                  >
                    <td className="px-6 py-4 max-w-md">
                      <div className="space-y-1">
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="font-bold text-gray-900">{usuario.nome}</span>
                          {usuario.id === idUsuarioAtual && (
                            <span className="px-2 py-0.5 rounded-full text-[11px] font-semibold bg-ifpb-tealLight text-ifpb-teal border border-ifpb-teal/20">
                              Você
                            </span>
                          )}
                        </div>
                        <p className="text-xs text-gray-500">
                          {usuario.username}
                          {usuario.cpf && (
                            <span className="ml-2 font-mono text-[11px] text-gray-400">
                              • CPF {formatarCpf(usuario.cpf)}
                            </span>
                          )}
                        </p>
                      </div>
                    </td>

                    <td className="px-6 py-4 whitespace-nowrap">
                      <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-md text-xs font-medium bg-gray-100 text-gray-700 border border-gray-200">
                        <Shield className="w-3 h-3" />
                        {ROTULO_ROLE[usuario.role] ?? usuario.role}
                      </span>
                    </td>

                    <td className="px-6 py-4 whitespace-nowrap">
                      <span
                        className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-md text-xs font-medium ${
                          usuario.nivelRestricao === 'SUPER_RESTRICAO'
                            ? 'bg-purple-50 text-purple-700 border border-purple-200'
                            : usuario.nivelRestricao === 'RESTRICAO_MODERADA'
                            ? 'bg-blue-50 text-blue-700 border border-blue-200'
                            : 'bg-gray-100 text-gray-700 border border-gray-200'
                        }`}
                      >
                        {usuario.nivelRestricao === 'SUPER_RESTRICAO' && <Lock className="w-3 h-3" />}
                        {ROTULO_NIVEL[usuario.nivelRestricao] ?? usuario.nivelRestricao}
                      </span>
                    </td>

                    <td className="px-6 py-4 whitespace-nowrap">
                      {usuario.autorizacaoSaude ? (
                        <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-semibold bg-emerald-100 text-emerald-800 border border-emerald-200">
                          <HeartPulse className="w-3.5 h-3.5 text-emerald-600" />
                          Autorizado
                        </span>
                      ) : (
                        <span className="inline-flex items-center px-2 py-0.5 rounded text-xs text-gray-500 bg-gray-100">
                          Padrão restrito
                        </span>
                      )}
                    </td>

                    <td className="px-6 py-4 whitespace-nowrap">
                      {usuario.sistema ? (
                        <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-semibold bg-slate-100 text-slate-700 border border-slate-200">
                          <ShieldCheck className="w-3.5 h-3.5 text-slate-600" />
                          Sistema
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-semibold bg-blue-50 text-blue-700 border border-blue-200">
                          <Sparkles className="w-3.5 h-3.5 text-blue-600" />
                          Personalizado
                        </span>
                      )}
                    </td>

                    <td className="px-6 py-4 whitespace-nowrap">
                      {usuario.acessoAtivo ? (
                        <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200">
                          <span className="w-2 h-2 rounded-full bg-emerald-500" />
                          Ativo
                        </span>
                      ) : (
                        <span className="inline-flex items-center px-3 py-1 rounded-full text-xs font-semibold bg-gray-100 text-gray-600 border border-gray-200">
                          Inativo
                        </span>
                      )}
                    </td>

                    <td className="px-6 py-4 text-right whitespace-nowrap">
                      <div className="inline-flex items-center justify-end gap-1.5">
                        {podeGerenciar(usuario) && (
                          <button
                            type="button"
                            onClick={() => abrirModalEdicao(usuario)}
                            className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-xs font-semibold border border-gray-300 text-gray-700 bg-white hover:bg-gray-50 cursor-pointer"
                            title="Editar usuário"
                          >
                            <Edit3 className="w-3.5 h-3.5" />
                            Editar
                          </button>
                        )}

                        {podeRevogarOuExcluir(usuario) && (
                          <>
                            <button
                              type="button"
                              onClick={() => void handleAlternarStatus(usuario)}
                              disabled={alternandoStatusId === usuario.id}
                              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-xs font-semibold border border-gray-300 text-gray-700 bg-white hover:bg-gray-50 cursor-pointer disabled:opacity-50"
                              title={usuario.acessoAtivo ? 'Revogar acesso' : 'Reativar acesso'}
                            >
                              <Power className="w-3.5 h-3.5" />
                              {usuario.acessoAtivo ? 'Revogar' : 'Ativar'}
                            </button>

                            <button
                              type="button"
                              onClick={() => setUsuarioParaExcluir(usuario)}
                              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-xs font-bold border border-red-200 text-red-700 bg-red-50 hover:bg-red-100 cursor-pointer"
                              title="Excluir usuário"
                            >
                              <Trash2 className="w-3.5 h-3.5" />
                              Excluir
                            </button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {modalAberto && (
        <ModalFormularioUsuario
          key={usuarioEmEdicao?.id ?? 'novo-usuario'}
          usuarioEmEdicao={usuarioEmEdicao}
          isAdmin={isAdmin}
          idUsuarioAtual={idUsuarioAtual}
          salvando={salvando}
          erroFormulario={erroFormulario}
          onFechar={() => {
            if (!salvando) {
              setModalAberto(false);
              setUsuarioEmEdicao(null);
            }
          }}
          onSalvar={handleSalvarUsuario}
        />
      )}

      {usuarioParaExcluir && (
        <ConfirmModal
          titulo="Excluir Usuário"
          mensagem={`Tem certeza que deseja excluir o usuário "${usuarioParaExcluir.nome}" (${usuarioParaExcluir.username})?`}
          textoConfirmar="Sim, Excluir Usuário"
          textoCancelar="Cancelar"
          variante="perigo"
          isLoading={excluindo}
          onConfirmar={handleConfirmarExclusao}
          onCancelar={() => setUsuarioParaExcluir(null)}
        />
      )}
    </div>
  );
};

export default PainelUsuarios;
