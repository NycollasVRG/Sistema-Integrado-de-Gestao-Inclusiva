import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import {
  AlertTriangle,
  Briefcase,
  CheckCircle2,
  Info,
  Link2,
  RotateCw,
  Save,
  Search,
  ShieldCheck,
  Trash2,
  UserCheck,
  Users,
} from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { VinculoService } from '../services/vinculoService';
import { CargoService } from '../services/cargoService';
import { GestaoEstudantesService } from '../services/gestaoEstudantesService';
import { isAbortError, toProblem } from '../services/apiClient';
import { ROTULO_ROLE, type Role } from '../types/auth';
import type { CargoDTO } from '../types/cargo';
import type { EstudanteResumo } from '../types/gestaoEstudantes';
import type {
  EscopoVinculo,
  ProfissionalVinculoDTO,
  VinculoEstudanteDTO,
} from '../types/vinculo';
import { CardAcessoRestrito } from '../components/CardAcessoRestrito';
import { ConfirmModal } from '../components/ConfirmModal';

interface PainelVinculosEstudantesProps {
  onNotificar?: (tipo: 'sucesso' | 'erro' | 'alerta', titulo: string, mensagem: string) => void;
}

const DESCRICAO_ESCOPO: Record<EscopoVinculo, { titulo: string; texto: string; classe: string }> = {
  SEMPRE: {
    titulo: 'Acesso estrito por vínculo',
    texto:
      'Este cargo visualiza exclusivamente os estudantes vinculados abaixo. Sem vínculos ativos, nenhum estudante aparece para este usuário.',
    classe: 'bg-amber-50 border-amber-200 text-amber-900',
  },
  QUANDO_VINCULADO: {
    titulo: 'Acesso condicional por vínculo',
    texto:
      'Sem vínculos cadastrados este profissional visualiza todos os estudantes. Ao vincular 1 ou mais estudantes, o acesso passa a ser restrito apenas aos selecionados.',
    classe: 'bg-blue-50 border-blue-200 text-blue-900',
  },
  ACESSO_TOTAL: {
    titulo: 'Perfil de gestão (acesso amplo)',
    texto:
      'Perfis de Coordenação e Administração mantêm acesso integral ao catálogo de estudantes; vínculos registrados aqui servem como referência organizacional.',
    classe: 'bg-slate-50 border-slate-200 text-slate-800',
  },
};

export const PainelVinculosEstudantes: React.FC<PainelVinculosEstudantesProps> = ({
  onNotificar,
}) => {
  const { isCoordenador } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();

  const [profissionais, setProfissionais] = useState<ProfissionalVinculoDTO[]>([]);
  const [estudantes, setEstudantes] = useState<EstudanteResumo[]>([]);
  const [totalEstudantesAtivos, setTotalEstudantesAtivos] = useState<number | null>(null);
  const [estudantesBuscaRemota, setEstudantesBuscaRemota] = useState<EstudanteResumo[] | null>(null);
  const [buscandoEstudantes, setBuscandoEstudantes] = useState(false);
  const [cargosAtivos, setCargosAtivos] = useState<CargoDTO[]>([]);
  const [vinculosDoSelecionado, setVinculosDoSelecionado] = useState<VinculoEstudanteDTO[]>([]);

  const [carregandoBase, setCarregandoBase] = useState(true);
  const [carregandoVinculos, setCarregandoVinculos] = useState(false);
  const [salvando, setSalvando] = useState(false);
  const [excluindo, setExcluindo] = useState(false);
  const [erroBase, setErroBase] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<{ tipo: 'sucesso' | 'erro'; texto: string } | null>(
    null,
  );

  // Filtros coluna esquerda (profissionais)
  const [buscaProfissional, setBuscaProfissional] = useState('');
  const [filtroRole, setFiltroRole] = useState<Role | 'TODOS'>('TODOS');
  const [profissionalSelecionadoId, setProfissionalSelecionadoId] = useState<string | null>(
    () => searchParams.get('usuarioId'),
  );

  // Estado de edição do profissional selecionado
  const [buscaEstudante, setBuscaEstudante] = useState('');
  const [estudantesMarcados, setEstudantesMarcados] = useState<Set<string>>(new Set());
  const [cargoSelecionadoId, setCargoSelecionadoId] = useState<string>('');
  const [cargoInicialId, setCargoInicialId] = useState<string>('');
  const [observacao, setObservacao] = useState<string>('');
  const [observacaoInicial, setObservacaoInicial] = useState<string>('');
  const [vinculoParaExcluir, setVinculoParaExcluir] = useState<VinculoEstudanteDTO | null>(null);
  const [profissionalPendenteId, setProfissionalPendenteId] = useState<string | null>(null);

  const carregarBase = useCallback(async (signal?: AbortSignal) => {
    setCarregandoBase(true);
    setErroBase(null);
    try {
      const [listaProf, paginaEstudantes, listaCargos] = await Promise.all([
        VinculoService.listarProfissionais({ apenasAtivos: false }, signal),
        GestaoEstudantesService.listar(
          { termo: '', curso: '', turma: '', tag: '', ativo: true, page: 0, size: 200 },
          signal,
        ),
        CargoService.listar({ apenasAtivos: true }, signal),
      ]);
      if (signal?.aborted) return;

      setProfissionais(listaProf);
      setEstudantes(paginaEstudantes.content);
      setTotalEstudantesAtivos(paginaEstudantes.totalElements);
      setCargosAtivos(listaCargos);

      setProfissionalSelecionadoId((atual) => {
        if (atual && listaProf.some((p) => p.id === atual)) return atual;
        const primeiroProfessor = listaProf.find((p) => p.role === 'PROFESSOR' && p.acessoAtivo);
        const primeiroAtivo = listaProf.find((p) => p.acessoAtivo);
        return primeiroProfessor?.id ?? primeiroAtivo?.id ?? listaProf[0]?.id ?? null;
      });
    } catch (e: unknown) {
      if (isAbortError(e) || signal?.aborted) return;
      const prob = toProblem(
        e,
        'Falha ao carregar vínculos',
        'Não foi possível carregar profissionais, estudantes e cargos.',
      );
      setErroBase(prob.detail);
    } finally {
      if (!signal?.aborted) setCarregandoBase(false);
    }
  }, []);

  useEffect(() => {
    if (!isCoordenador) return;
    const controlador = new AbortController();
    void carregarBase(controlador.signal);
    return () => controlador.abort();
  }, [isCoordenador, carregarBase]);

  const profissionalSelecionado = useMemo(
    () => profissionais.find((p) => p.id === profissionalSelecionadoId) ?? null,
    [profissionais, profissionalSelecionadoId],
  );

  const carregarVinculosDoProfissional = useCallback(
    async (profissional: ProfissionalVinculoDTO, signal?: AbortSignal) => {
      setCarregandoVinculos(true);
      try {
        const lista = await VinculoService.listarPorProfissional(profissional.id, signal);
        if (signal?.aborted) return;
        setVinculosDoSelecionado(lista);
        setEstudantesMarcados(new Set(lista.map((v) => v.alunoId)));

        const cargoExistente = lista.find((v) => v.cargoId)?.cargoId;
        let cargoDefinido = '';
        if (cargoExistente) {
          cargoDefinido = cargoExistente;
        } else {
          const cargoPadraoRole = cargosAtivos.find(
            (c) => c.codigo.toUpperCase() === profissional.role.toUpperCase(),
          );
          cargoDefinido = cargoPadraoRole?.id ?? '';
        }
        const obsDefinida = lista.find((v) => v.observacao)?.observacao ?? '';
        setCargoSelecionadoId(cargoDefinido);
        setCargoInicialId(cargoDefinido);
        setObservacao(obsDefinida);
        setObservacaoInicial(obsDefinida);
      } catch (e: unknown) {
        if (isAbortError(e) || signal?.aborted) return;
        const prob = toProblem(
          e,
          'Erro ao carregar vínculos',
          'Não foi possível consultar os estudantes vinculados a este profissional.',
        );
        setFeedback({ tipo: 'erro', texto: prob.detail });
        setVinculosDoSelecionado([]);
        setEstudantesMarcados(new Set());
        setCargoInicialId('');
        setObservacaoInicial('');
      } finally {
        if (!signal?.aborted) setCarregandoVinculos(false);
      }
    },
    [cargosAtivos],
  );

  useEffect(() => {
    if (!isCoordenador || !profissionalSelecionado) return;
    const controlador = new AbortController();
    void carregarVinculosDoProfissional(profissionalSelecionado, controlador.signal);
    return () => controlador.abort();
  }, [isCoordenador, profissionalSelecionado, carregarVinculosDoProfissional]);

  const efetivarTrocaProfissional = (id: string) => {
    setProfissionalSelecionadoId(id);
    setFeedback(null);
    setSearchParams({ usuarioId: id }, { replace: true });
  };

  const precisaBuscaRemotaEstudantes =
    totalEstudantesAtivos === null || totalEstudantesAtivos > estudantes.length;

  const atualizarBuscaEstudante = (valor: string) => {
    setBuscaEstudante(valor);
    if (!valor.trim() || !precisaBuscaRemotaEstudantes) {
      setEstudantesBuscaRemota(null);
      setBuscandoEstudantes(false);
    } else {
      setBuscandoEstudantes(true);
    }
  };

  useEffect(() => {
    const termo = buscaEstudante.trim();
    if (!termo || !precisaBuscaRemotaEstudantes) return;

    const controlador = new AbortController();
    const timer = window.setTimeout(() => {
      GestaoEstudantesService.listar(
        { termo, curso: '', turma: '', tag: '', ativo: true, page: 0, size: 200 },
        controlador.signal,
      )
        .then((pagina) => {
          if (!controlador.signal.aborted) {
            setEstudantesBuscaRemota(pagina.content);
          }
        })
        .catch(() => {
          // Mantém filtragem local caso a busca remota falhe.
        })
        .finally(() => {
          if (!controlador.signal.aborted) {
            setBuscandoEstudantes(false);
          }
        });
    }, 300);

    return () => {
      window.clearTimeout(timer);
      controlador.abort();
    };
  }, [buscaEstudante, precisaBuscaRemotaEstudantes]);

  const profissionaisFiltrados = useMemo(() => {
    const termo = buscaProfissional.trim().toLowerCase();
    return profissionais.filter((p) => {
      const bateRole = filtroRole === 'TODOS' || p.role === filtroRole;
      const bateBusca =
        !termo ||
        p.nome.toLowerCase().includes(termo) ||
        p.username.toLowerCase().includes(termo) ||
        (ROTULO_ROLE[p.role] ?? p.role).toLowerCase().includes(termo);
      return bateRole && bateBusca;
    });
  }, [profissionais, filtroRole, buscaProfissional]);

  const catalogoEstudantes = useMemo(() => {
    const mapa = new Map<string, EstudanteResumo>();
    for (const est of estudantes) {
      mapa.set(est.id, est);
    }
    if (estudantesBuscaRemota) {
      for (const est of estudantesBuscaRemota) {
        mapa.set(est.id, est);
      }
    }
    for (const v of vinculosDoSelecionado) {
      if (!mapa.has(v.alunoId)) {
        mapa.set(v.alunoId, {
          id: v.alunoId,
          nomeCompleto: v.alunoNome,
          matricula: v.alunoMatricula,
          curso: v.alunoCurso ?? '',
          turma: v.alunoTurma ?? '',
          status: 'ATIVO',
          ativo: true,
          tagsDificuldade: [],
        });
      }
    }
    return Array.from(mapa.values());
  }, [estudantes, estudantesBuscaRemota, vinculosDoSelecionado]);

  const estudantesFiltrados = useMemo(() => {
    const termo = buscaEstudante.trim().toLowerCase();
    if (!termo) return catalogoEstudantes;
    if (estudantesBuscaRemota) return estudantesBuscaRemota;
    return catalogoEstudantes.filter(
      (a) =>
        a.nomeCompleto.toLowerCase().includes(termo) ||
        a.matricula.toLowerCase().includes(termo) ||
        (a.curso ?? '').toLowerCase().includes(termo) ||
        (a.turma ?? '').toLowerCase().includes(termo),
    );
  }, [catalogoEstudantes, estudantesBuscaRemota, buscaEstudante]);

  const idsAtualmenteVinculados = useMemo(
    () => new Set(vinculosDoSelecionado.map((v) => v.alunoId)),
    [vinculosDoSelecionado],
  );

  const possuiAlteracoesPendentes = useMemo(() => {
    if (cargoSelecionadoId !== cargoInicialId) return true;
    if (observacao !== observacaoInicial) return true;
    if (estudantesMarcados.size !== idsAtualmenteVinculados.size) return true;
    for (const id of estudantesMarcados) {
      if (!idsAtualmenteVinculados.has(id)) return true;
    }
    return false;
  }, [
    cargoSelecionadoId,
    cargoInicialId,
    observacao,
    observacaoInicial,
    estudantesMarcados,
    idsAtualmenteVinculados,
  ]);

  const selecionarProfissional = (id: string) => {
    if (id === profissionalSelecionadoId) return;
    if (possuiAlteracoesPendentes) {
      setProfissionalPendenteId(id);
      return;
    }
    efetivarTrocaProfissional(id);
  };

  const stats = useMemo(() => {
    const ativos = profissionais.filter((p) => p.acessoAtivo).length;
    const totalVinculos = profissionais.reduce((acc, p) => acc + p.totalEstudantesVinculados, 0);
    const professoresComVinculo = profissionais.filter(
      (p) => p.role === 'PROFESSOR' && p.totalEstudantesVinculados > 0,
    ).length;
    return {
      ativos,
      totalVinculos,
      professoresComVinculo,
      cargosAtivos: cargosAtivos.length,
    };
  }, [profissionais, cargosAtivos]);

  const alternarEstudante = (alunoId: string) => {
    setEstudantesMarcados((prev) => {
      const proximo = new Set(prev);
      if (proximo.has(alunoId)) {
        proximo.delete(alunoId);
      } else {
        proximo.add(alunoId);
      }
      return proximo;
    });
  };

  const marcarTodosFiltrados = () => {
    setEstudantesMarcados((prev) => {
      const proximo = new Set(prev);
      for (const a of estudantesFiltrados) {
        proximo.add(a.id);
      }
      return proximo;
    });
  };

  const limparSelecao = () => {
    setEstudantesMarcados(new Set());
  };

  const handleSalvarVinculos = async () => {
    if (!profissionalSelecionado) return;
    setSalvando(true);
    setFeedback(null);
    try {
      const atualizados = await VinculoService.sincronizarEstudantes(profissionalSelecionado.id, {
        alunosIds: Array.from(estudantesMarcados),
        cargoId: cargoSelecionadoId || null,
        observacao: observacao.trim() || null,
      });

      setVinculosDoSelecionado(atualizados);
      setEstudantesMarcados(new Set(atualizados.map((v) => v.alunoId)));
      setCargoInicialId(cargoSelecionadoId);
      setObservacaoInicial(observacao.trim());
      setProfissionais((prev) =>
        prev.map((p) =>
          p.id === profissionalSelecionado.id
            ? { ...p, totalEstudantesVinculados: atualizados.length }
            : p,
        ),
      );

      const msg = `Vínculos de ${profissionalSelecionado.nome} atualizados (${atualizados.length} estudante(s) vinculado(s)).`;
      setFeedback({ tipo: 'sucesso', texto: msg });
      onNotificar?.('sucesso', 'Vínculos Salvos', msg);
    } catch (e: unknown) {
      const prob = toProblem(
        e,
        'Falha ao salvar vínculos',
        'Não foi possível atualizar os vínculos deste profissional.',
      );
      setFeedback({ tipo: 'erro', texto: prob.detail });
      onNotificar?.('erro', prob.title, prob.detail);
    } finally {
      setSalvando(false);
    }
  };

  const handleConfirmarDesvincular = async () => {
    if (!vinculoParaExcluir) return;
    setExcluindo(true);
    setFeedback(null);
    try {
      await VinculoService.desvincular(vinculoParaExcluir.id);
      const restante = vinculosDoSelecionado.filter((v) => v.id !== vinculoParaExcluir.id);
      setVinculosDoSelecionado(restante);
      setEstudantesMarcados((prev) => {
        const proximo = new Set(prev);
        proximo.delete(vinculoParaExcluir.alunoId);
        return proximo;
      });
      setProfissionais((prev) =>
        prev.map((p) =>
          p.id === vinculoParaExcluir.usuarioId
            ? { ...p, totalEstudantesVinculados: Math.max(0, p.totalEstudantesVinculados - 1) }
            : p,
        ),
      );

      const msg = `Estudante ${vinculoParaExcluir.alunoNome} desvinculado de ${vinculoParaExcluir.usuarioNome}.`;
      setFeedback({ tipo: 'sucesso', texto: msg });
      onNotificar?.('sucesso', 'Vínculo Removido', msg);
      setVinculoParaExcluir(null);
    } catch (e: unknown) {
      const prob = toProblem(
        e,
        'Erro ao desvincular',
        'Não foi possível remover o vínculo selecionado.',
      );
      setFeedback({ tipo: 'erro', texto: prob.detail });
      onNotificar?.('erro', prob.title, prob.detail);
    } finally {
      setExcluindo(false);
    }
  };

  if (!isCoordenador) {
    return (
      <CardAcessoRestrito
        mensagem="Apenas o(a) Coordenador(a) da CLAI possui permissão para vincular estudantes a professores e demais cargos."
      />
    );
  }

  return (
    <div className="space-y-6">
      {/* Cabeçalho */}
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <div className="flex items-center space-x-2 text-ifpb-teal font-semibold text-xs uppercase tracking-wider">
            <UserCheck className="w-4 h-4" />
            <span>Coordenação da CLAI</span>
          </div>
          <h1 className="text-2xl font-bold text-gray-900 mt-1">
            Vínculos de Estudantes por Profissional
          </h1>
          <p className="text-sm text-gray-600 mt-0.5">
            Defina quais estudantes cada professor ou profissional de outro cargo pode acompanhar no
            SIGI.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <Link
            to="/cargos"
            className="inline-flex items-center gap-2 px-3.5 py-2 border border-gray-300 rounded-lg text-xs font-semibold text-gray-700 bg-white hover:bg-gray-50 transition-colors"
          >
            <Briefcase className="w-3.5 h-3.5 text-ifpb-teal" />
            Gerir Cargos
          </Link>

          <button
            type="button"
            onClick={() => void carregarBase()}
            disabled={carregandoBase}
            className="inline-flex items-center gap-2 px-4 py-2 border border-gray-300 rounded-lg text-xs font-semibold text-gray-700 bg-white hover:bg-gray-50 transition-colors cursor-pointer disabled:opacity-50"
          >
            <RotateCw className={`w-3.5 h-3.5 ${carregandoBase ? 'animate-spin' : ''}`} />
            Atualizar
          </button>
        </div>
      </div>

      {/* Cards de resumo */}
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        <div className="bg-white border border-gray-200 rounded-xl p-4 shadow-xs flex items-center space-x-3.5">
          <div className="p-2.5 bg-ifpb-tealLight text-ifpb-teal rounded-lg">
            <Users className="w-5 h-5" />
          </div>
          <div>
            <span className="text-[11px] text-gray-500 uppercase font-semibold">
              Profissionais Ativos
            </span>
            <p className="text-xl font-bold text-gray-900">{stats.ativos}</p>
          </div>
        </div>

        <div className="bg-white border border-gray-200 rounded-xl p-4 shadow-xs flex items-center space-x-3.5">
          <div className="p-2.5 bg-emerald-50 text-emerald-700 rounded-lg">
            <Link2 className="w-5 h-5" />
          </div>
          <div>
            <span className="text-[11px] text-gray-500 uppercase font-semibold">
              Vínculos Ativos
            </span>
            <p className="text-xl font-bold text-emerald-700">{stats.totalVinculos}</p>
          </div>
        </div>

        <div className="bg-white border border-gray-200 rounded-xl p-4 shadow-xs flex items-center space-x-3.5">
          <div className="p-2.5 bg-blue-50 text-blue-700 rounded-lg">
            <ShieldCheck className="w-5 h-5" />
          </div>
          <div>
            <span className="text-[11px] text-gray-500 uppercase font-semibold">
              Professores Vinculados
            </span>
            <p className="text-xl font-bold text-blue-700">{stats.professoresComVinculo}</p>
          </div>
        </div>

        <div className="bg-white border border-gray-200 rounded-xl p-4 shadow-xs flex items-center space-x-3.5">
          <div className="p-2.5 bg-slate-100 text-slate-700 rounded-lg">
            <Briefcase className="w-5 h-5" />
          </div>
          <div>
            <span className="text-[11px] text-gray-500 uppercase font-semibold">
              Cargos Ativos no Catálogo
            </span>
            <p className="text-xl font-bold text-slate-900">{stats.cargosAtivos}</p>
          </div>
        </div>
      </div>

      {/* Feedback */}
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

      {erroBase && (
        <div className="bg-white border border-red-200 rounded-xl p-8 text-center text-red-700 space-y-2">
          <AlertTriangle className="w-8 h-8 text-red-600 mx-auto" />
          <p className="text-sm font-semibold">{erroBase}</p>
          <button
            type="button"
            onClick={() => void carregarBase()}
            className="text-xs text-ifpb-teal font-bold hover:underline cursor-pointer"
          >
            Tentar novamente
          </button>
        </div>
      )}

      {!erroBase && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          {/* Coluna esquerda: lista de profissionais */}
          <section className="lg:col-span-4 bg-white border border-gray-200 rounded-xl shadow-xs overflow-hidden">
            <div className="p-4 border-b border-gray-100 space-y-3">
              <h2 className="text-sm font-bold text-gray-900">1. Selecione o Profissional</h2>

              <div className="relative">
                <Search className="w-4 h-4 text-gray-400 absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={buscaProfissional}
                  onChange={(e) => setBuscaProfissional(e.target.value)}
                  placeholder="Buscar por nome ou username..."
                  className="w-full pl-9 pr-3 py-2 border border-gray-300 rounded-lg text-xs focus:outline-none focus:ring-2 focus:ring-ifpb-teal"
                />
              </div>

              <select
                value={filtroRole}
                onChange={(e) => setFiltroRole(e.target.value as Role | 'TODOS')}
                aria-label="Filtrar profissionais por cargo"
                className="w-full px-3 py-2 border border-gray-300 rounded-lg text-xs bg-white text-gray-700 focus:outline-none focus:ring-2 focus:ring-ifpb-teal"
              >
                <option value="TODOS">Todos os Perfis</option>
                <option value="PROFESSOR">Professor</option>
                <option value="ALUNO_APOIADOR">Aluno Apoiador</option>
                <option value="CLAI_PSICOPEDAGOGO">Psicopedagogo CLAI</option>
                <option value="COORDENADOR">Coordenador</option>
                <option value="ADMIN">Administrador</option>
              </select>
            </div>

            <div className="divide-y divide-gray-100 max-h-[560px] overflow-y-auto">
              {carregandoBase ? (
                <div className="p-8 text-center text-gray-500">
                  <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-ifpb-teal mx-auto mb-2" />
                  <p className="text-xs">Carregando profissionais...</p>
                </div>
              ) : profissionaisFiltrados.length === 0 ? (
                <div className="p-6 text-center text-xs text-gray-500">
                  Nenhum profissional encontrado com esse filtro.
                </div>
              ) : (
                profissionaisFiltrados.map((prof) => {
                  const selecionado = prof.id === profissionalSelecionadoId;
                  return (
                    <button
                      key={prof.id}
                      type="button"
                      onClick={() => selecionarProfissional(prof.id)}
                      className={`w-full text-left px-4 py-3 transition-colors cursor-pointer ${
                        selecionado
                          ? 'bg-ifpb-tealLight/70 border-l-4 border-ifpb-teal'
                          : 'hover:bg-gray-50 border-l-4 border-transparent'
                      }`}
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div className="min-w-0">
                          <p className="text-sm font-semibold text-gray-900 truncate">
                            {prof.nome}
                          </p>
                          <p className="text-xs text-gray-500 truncate">{prof.username}</p>
                        </div>
                        <span
                          className={`shrink-0 px-2 py-0.5 rounded-full text-[11px] font-semibold ${
                            prof.totalEstudantesVinculados > 0
                              ? 'bg-emerald-100 text-emerald-800'
                              : 'bg-gray-100 text-gray-600'
                          }`}
                        >
                          {prof.totalEstudantesVinculados} aluno(s)
                        </span>
                      </div>

                      <div className="mt-2 flex flex-wrap items-center gap-1.5">
                        <span className="px-2 py-0.5 rounded text-[11px] font-medium bg-gray-100 text-gray-700 border border-gray-200">
                          {ROTULO_ROLE[prof.role] ?? prof.role}
                        </span>
                        {!prof.acessoAtivo && (
                          <span className="px-2 py-0.5 rounded text-[11px] font-semibold bg-red-50 text-red-700 border border-red-200">
                            Acesso Inativo
                          </span>
                        )}
                      </div>
                    </button>
                  );
                })
              )}
            </div>
          </section>

          {/* Coluna direita: estudantes vinculados e seleção */}
          <section className="lg:col-span-8 space-y-5">
            {!profissionalSelecionado ? (
              <div className="bg-white border border-gray-200 rounded-xl p-10 text-center text-sm text-gray-500">
                Selecione um profissional na lista ao lado para gerenciar os estudantes vinculados.
              </div>
            ) : (
              <>
                <div className="bg-white border border-gray-200 rounded-xl shadow-xs p-5 space-y-4">
                  <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 border-b border-gray-100 pb-4">
                    <div>
                      <h2 className="text-base font-bold text-gray-900">
                        2. Estudantes sob responsabilidade de {profissionalSelecionado.nome}
                      </h2>
                      <p className="text-xs text-gray-500 mt-0.5">
                        {profissionalSelecionado.username} &bull;{' '}
                        {ROTULO_ROLE[profissionalSelecionado.role] ?? profissionalSelecionado.role}
                      </p>
                    </div>

                    <button
                      type="button"
                      onClick={() => void handleSalvarVinculos()}
                      disabled={
                        salvando || carregandoVinculos || !profissionalSelecionado.acessoAtivo
                      }
                      className="inline-flex items-center justify-center gap-2 px-4 py-2 rounded-lg text-xs font-bold text-white bg-ifpb-teal hover:bg-ifpb-tealHover shadow-xs transition-colors cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed"
                    >
                      <Save className="w-4 h-4" />
                      {salvando ? 'Salvando...' : 'Salvar Vínculos'}
                    </button>
                  </div>

                  {/* Faixa de política de visibilidade */}
                  {(() => {
                    const info =
                      DESCRICAO_ESCOPO[profissionalSelecionado.escopoVinculo] ??
                      DESCRICAO_ESCOPO.QUANDO_VINCULADO;
                    return (
                      <div className={`p-3 rounded-lg border text-xs flex items-start gap-2.5 ${info.classe}`}>
                        <Info className="w-4 h-4 shrink-0 mt-0.5" />
                        <div>
                          <p className="font-semibold">{info.titulo}</p>
                          <p className="mt-0.5 opacity-90">{info.texto}</p>
                        </div>
                      </div>
                    );
                  })()}

                  {!profissionalSelecionado.acessoAtivo && (
                    <div className="p-3 rounded-lg border bg-red-50 border-red-200 text-xs text-red-800 flex items-center gap-2">
                      <AlertTriangle className="w-4 h-4 shrink-0" />
                      <span>
                        Este profissional está com acesso inativo e não pode receber novos vínculos.
                      </span>
                    </div>
                  )}

                  {/* Cargo de atuação (integrado ao CRUD de cargos) e Observação */}
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                    <div>
                      <label
                        htmlFor="vinculo-cargo"
                        className="block text-xs font-semibold text-gray-700 mb-1"
                      >
                        Cargo de Atuação no Vínculo (Catálogo de Cargos)
                      </label>
                      <select
                        id="vinculo-cargo"
                        value={cargoSelecionadoId}
                        onChange={(e) => setCargoSelecionadoId(e.target.value)}
                        className="w-full px-3 py-2 border border-gray-300 rounded-lg text-xs bg-white text-gray-800 focus:outline-none focus:ring-2 focus:ring-ifpb-teal"
                      >
                        <option value="">Padrão do perfil ({profissionalSelecionado.role})</option>
                        {cargosAtivos.map((cargo) => (
                          <option key={cargo.id} value={cargo.id}>
                            {cargo.nome} ({cargo.codigo})
                          </option>
                        ))}
                      </select>
                    </div>

                    <div>
                      <label
                        htmlFor="vinculo-observacao"
                        className="block text-xs font-semibold text-gray-700 mb-1"
                      >
                        Observação / Disciplina (opcional)
                      </label>
                      <input
                        id="vinculo-observacao"
                        type="text"
                        value={observacao}
                        onChange={(e) => setObservacao(e.target.value)}
                        maxLength={500}
                        placeholder="Ex.: Professor de Matemática - Turma P4"
                        className="w-full px-3 py-2 border border-gray-300 rounded-lg text-xs focus:outline-none focus:ring-2 focus:ring-ifpb-teal"
                      />
                    </div>
                  </div>

                  {/* Seleção de estudantes */}
                  <div className="space-y-3 pt-1">
                    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                      <div className="relative flex-1">
                        <Search className="w-4 h-4 text-gray-400 absolute left-3 top-1/2 -translate-y-1/2" />
                        <input
                          type="text"
                          value={buscaEstudante}
                          onChange={(e) => atualizarBuscaEstudante(e.target.value)}
                          placeholder="Filtrar estudantes por nome, matrícula, curso ou turma..."
                          className="w-full pl-9 pr-3 py-2 border border-gray-300 rounded-lg text-xs focus:outline-none focus:ring-2 focus:ring-ifpb-teal"
                        />
                      </div>

                      <div className="flex items-center gap-2 shrink-0">
                        <button
                          type="button"
                          onClick={marcarTodosFiltrados}
                          className="px-2.5 py-1.5 rounded-md border border-gray-300 text-xs font-semibold text-gray-700 hover:bg-gray-50 cursor-pointer"
                        >
                          Marcar visíveis
                        </button>
                        <button
                          type="button"
                          onClick={limparSelecao}
                          className="px-2.5 py-1.5 rounded-md border border-gray-300 text-xs font-semibold text-gray-700 hover:bg-gray-50 cursor-pointer"
                        >
                          Limpar seleção
                        </button>
                      </div>
                    </div>

                    <div className="flex items-center justify-between text-xs text-gray-600">
                      <span>
                        <strong>{estudantesMarcados.size}</strong> de{' '}
                        {totalEstudantesAtivos ?? catalogoEstudantes.length} estudante(s) ativo(s)
                        selecionado(s)
                        {buscandoEstudantes && (
                          <span className="ml-2 text-ifpb-teal">• Pesquisando no catálogo...</span>
                        )}
                      </span>
                      {possuiAlteracoesPendentes && (
                        <span className="text-amber-700 font-semibold">
                          Alterações não salvas
                        </span>
                      )}
                    </div>

                    {carregandoVinculos ? (
                      <div className="p-8 text-center text-gray-500">
                        <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-ifpb-teal mx-auto mb-2" />
                        <p className="text-xs">Carregando vínculos do profissional...</p>
                      </div>
                    ) : estudantesFiltrados.length === 0 ? (
                      <div className="p-6 text-center text-xs text-gray-500 border border-dashed border-gray-200 rounded-lg">
                        Nenhum estudante ativo encontrado com esse filtro.
                      </div>
                    ) : (
                      <div className="border border-gray-200 rounded-lg divide-y divide-gray-100 max-h-72 overflow-y-auto">
                        {estudantesFiltrados.map((estudante) => {
                          const marcado = estudantesMarcados.has(estudante.id);
                          const jaVinculado = idsAtualmenteVinculados.has(estudante.id);
                          return (
                            <label
                              key={estudante.id}
                              className={`flex items-center justify-between gap-3 px-4 py-2.5 cursor-pointer transition-colors ${
                                marcado ? 'bg-ifpb-tealLight/40' : 'hover:bg-gray-50'
                              }`}
                            >
                              <div className="flex items-center gap-3 min-w-0">
                                <input
                                  type="checkbox"
                                  checked={marcado}
                                  onChange={() => alternarEstudante(estudante.id)}
                                  className="h-4 w-4 rounded border-gray-300 text-ifpb-teal focus:ring-ifpb-teal"
                                />
                                <div className="min-w-0">
                                  <p className="text-sm font-medium text-gray-900 truncate">
                                    {estudante.nomeCompleto}
                                  </p>
                                  <p className="text-xs text-gray-500 truncate">
                                    <span className="font-mono">{estudante.matricula}</span> &bull;{' '}
                                    {estudante.curso || 'Sem curso'} / {estudante.turma || 'Sem turma'}
                                  </p>
                                </div>
                              </div>

                              {jaVinculado && (
                                <span className="shrink-0 px-2 py-0.5 rounded-full text-[11px] font-semibold bg-emerald-100 text-emerald-800">
                                  Vinculado
                                </span>
                              )}
                            </label>
                          );
                        })}
                      </div>
                    )}
                  </div>
                </div>

                {/* Tabela de vínculos atualmente salvos */}
                <div className="bg-white border border-gray-200 rounded-xl shadow-xs overflow-hidden">
                  <div className="px-5 py-3.5 border-b border-gray-100 flex items-center justify-between">
                    <h3 className="text-sm font-bold text-gray-900">
                      Vínculos Salvos ({vinculosDoSelecionado.length})
                    </h3>
                  </div>

                  {vinculosDoSelecionado.length === 0 ? (
                    <div className="p-6 text-center text-xs text-gray-500">
                      Nenhum estudante vinculado atualmente a {profissionalSelecionado.nome}.
                    </div>
                  ) : (
                    <div className="overflow-x-auto">
                      <table className="w-full text-left text-xs text-gray-600">
                        <thead className="bg-gray-50 border-b border-gray-200 uppercase font-bold text-gray-500">
                          <tr>
                            <th scope="col" className="px-4 py-3">Estudante</th>
                            <th scope="col" className="px-4 py-3">Cargo no Vínculo</th>
                            <th scope="col" className="px-4 py-3">Observação</th>
                            <th scope="col" className="px-4 py-3 text-right">Ação</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-gray-100">
                          {vinculosDoSelecionado.map((vinculo) => (
                            <tr key={vinculo.id} className="hover:bg-gray-50/70">
                              <td className="px-4 py-3">
                                <p className="font-semibold text-gray-900">{vinculo.alunoNome}</p>
                                <p className="text-[11px] text-gray-500">
                                  <span className="font-mono">{vinculo.alunoMatricula}</span> &bull;{' '}
                                  {vinculo.alunoCurso || '—'} / {vinculo.alunoTurma || '—'}
                                </p>
                              </td>
                              <td className="px-4 py-3 whitespace-nowrap">
                                <span className="px-2 py-0.5 rounded bg-gray-100 text-gray-700 border border-gray-200 font-medium">
                                  {vinculo.cargoNome ??
                                    ROTULO_ROLE[vinculo.usuarioRole] ??
                                    vinculo.usuarioRole}
                                </span>
                              </td>
                              <td className="px-4 py-3 max-w-xs truncate">
                                {vinculo.observacao || <span className="text-gray-400">—</span>}
                              </td>
                              <td className="px-4 py-3 text-right whitespace-nowrap">
                                <button
                                  type="button"
                                  onClick={() => setVinculoParaExcluir(vinculo)}
                                  className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-xs font-semibold border border-red-200 text-red-700 bg-red-50 hover:bg-red-100 cursor-pointer"
                                >
                                  <Trash2 className="w-3.5 h-3.5" />
                                  Desvincular
                                </button>
                              </td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>
              </>
            )}
          </section>
        </div>
      )}

      {profissionalPendenteId && (
        <ConfirmModal
          titulo="Descartar alterações não salvas?"
          mensagem="Existem alterações pendentes nos vínculos do profissional atual. Deseja descartá-las e trocar de profissional?"
          textoConfirmar="Descartar e Trocar"
          textoCancelar="Continuar Editando"
          variante="perigo"
          onConfirmar={() => {
            const destinoId = profissionalPendenteId;
            setProfissionalPendenteId(null);
            efetivarTrocaProfissional(destinoId);
          }}
          onCancelar={() => setProfissionalPendenteId(null)}
        />
      )}

      {vinculoParaExcluir && (
        <ConfirmModal
          titulo="Remover Vínculo"
          mensagem={`Deseja desvincular o estudante "${vinculoParaExcluir.alunoNome}" de "${vinculoParaExcluir.usuarioNome}"?`}
          textoConfirmar="Sim, Desvincular"
          textoCancelar="Cancelar"
          variante="perigo"
          isLoading={excluindo}
          onConfirmar={handleConfirmarDesvincular}
          onCancelar={() => setVinculoParaExcluir(null)}
        />
      )}
    </div>
  );
};

export default PainelVinculosEstudantes;
