import React, { useState, useEffect, useRef, useCallback } from 'react';
import {
  Routes,
  Route,
  Navigate,
  useNavigate,
  useLocation,
  useMatch,
  useParams,
} from 'react-router-dom';
import { AlertTriangle, ArrowLeft, Users } from 'lucide-react';
import { LayoutAutenticado } from './components/LayoutAutenticado';
import { TelaAluno } from './components/TelaAluno';
import { FormularioEstudoDeCaso } from './components/FormularioEstudoDeCaso';
import { FormularioPei } from './components/FormularioPei';
import { ToastAlert, type ToastMessage } from './components/ToastAlert';
import { StudentHeader } from './components/StudentHeader';
import { Timeline } from './components/Timeline';
import { ProntuarioQuickActions } from './components/ProntuarioQuickActions';
import { ModalNovoAtendimento } from './components/ModalNovoAtendimento';
import { ModalNovoEstudo } from './components/ModalNovoEstudo';
import { ModalAta, type AcaoAta } from './components/ModalAta';
import { ModalDetalheAta } from './components/ModalDetalheAta';
import { SecaoAtasReuniao } from './components/SecaoAtasReuniao';
import { ModalConfirmacaoAcao } from './components/ModalConfirmacaoAcao';
import { EstudoDeCasoService } from './services/estudoDeCasoService';
import { PeiService } from './services/peiService';
import { GestaoEstudantesService } from './services/gestaoEstudantesService';
import { estudanteParaHeader } from './services/alunoService';
import type { EstudanteResumo } from './types/gestaoEstudantes';
import { getTimeline } from './services/timelineService';
import { AtaService } from './services/ataService';
import { ProntuarioService } from './services/prontuarioService';
import { isAbortError } from './services/apiClient';
import { notificarAlteracaoNotificacoes } from './services/notificacaoService';
import { FormularioPea } from './components/FormularioPea';
import { PeaService } from './services/peaService';
import { FormularioPlanoAcao } from './components/FormularioPlanoAcao';
import { FormularioRai } from './components/FormularioRai';
import { RaiService } from './services/raiService';
import type { RaiRequestDTO, RaiResponseDTO } from './types/rai';
import { PlanoAcaoService } from './services/planoAcaoService';
import type { DadosFormularioPei, PeiResponseDTO } from './types/pei';
import type { AlunoHeaderData } from './types/alunoHeader';
import type { TimelineEventDTO } from './types/timeline';
import type { AtaReuniaoResponseDTO } from './types/ata';
import type { NovoAtendimentoResponseDTO } from './types/prontuarioAcoes';
import type { DadosFormularioPea, PeaResponseDTO } from './types/pea';
import type { DadosFormularioPlanoAcao, PlanoAcaoResponseDTO } from './types/planoAcao';
import type {
  AlunoModalData,
  ProntuarioModalTipo,
} from './types/prontuarioAcoes';
import type {
  Aluno,
  DadosFormularioEstudo,
  EstudoDeCasoResponseDTO,
  EstudoDeCasoUpdateDTO,
  IndicadorReutilizavel,
  ProblemDetailRFC9457,
} from './types/estudoDeCaso';
import { AreaGestaoEstudantes } from './components/AreaGestaoEstudantes';
import { Login } from './pages/Login';
import { RotaProtegida } from './components/RotaProtegida';
import { ModalAcessoNegadoLGPD } from './components/ModalAcessoNegadoLGPD';
import { useAuth } from './contexts/AuthContext';
import { PainelAdminUsuarios } from './pages/PainelAdminUsuarios';
import { PainelAdminAuditoria } from './pages/PainelAdminAuditoria';
import { PainelCargos } from './pages/PainelCargos';
import { PainelVinculosEstudantes } from './pages/PainelVinculosEstudantes';
import { SecaoProntuarioRbac } from './components/SecaoProntuarioRbac';
import { FormularioEstudante } from './pages/FormularioEstudante';
import { IndicarEstudante } from './pages/IndicarEstudante';
import { TriagemIndicacoes } from './pages/TriagemIndicacoes';
import { DashboardAlertas } from './pages/DashboardAlertas';
import { AdaptacaoDua } from './pages/AdaptacaoDua';
import { InicioAdmin } from './pages/inicio/InicioAdmin';
import { InicioCoordenador } from './pages/inicio/InicioCoordenador';
import { InicioPsicopedagogo } from './pages/inicio/InicioPsicopedagogo';
import { InicioProfessor } from './pages/inicio/InicioProfessor';
import { InicioAlunoApoiador } from './pages/inicio/InicioAlunoApoiador';
import type { Role } from './types/auth';
import { obterRotaInicialPorRole, SUBTITULO_INICIO_POR_ROLE } from './utils/rotasPorCargo';

function resumoParaAluno(estudante: EstudanteResumo): Aluno {
  return {
    id: estudante.id,
    nome: estudante.nomeCompleto,
    matricula: estudante.matricula,
    curso: estudante.curso,
    turma: estudante.turma,
  };
}

function ehEstudoConcluido(estudo: EstudoDeCasoResponseDTO): boolean {
  return estudo.status === 'ATIVO' || estudo.status === 'ENCERRADO';
}

function ordenarPorVersaoDesc(estudos: EstudoDeCasoResponseDTO[]): EstudoDeCasoResponseDTO[] {
  return [...estudos].sort((a, b) => (b.versao ?? 1) - (a.versao ?? 1));
}

const RedirecionarParaProntuario: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  return <Navigate to={id ? `/estudantes/${id}/prontuario` : '/estudantes'} replace />;
};

const RedirecionarParaInicioDoCargo: React.FC = () => {
  const { sessao } = useAuth();
  return <Navigate to={obterRotaInicialPorRole(sessao?.role)} replace />;
};

const RotaInicioPorCargo: React.FC<{ rolePermitida: Role; children: React.ReactNode }> = ({
  rolePermitida,
  children,
}) => {
  const { sessao } = useAuth();
  if (!sessao) return <Navigate to="/" replace />;
  if (sessao.role !== rolePermitida) {
    return <Navigate to={obterRotaInicialPorRole(sessao.role)} replace />;
  }
  return <>{children}</>;
};

const CardCarregamento: React.FC<{ mensagem: string }> = ({ mensagem }) => (
  <div className="bg-white rounded-lg shadow-sm border border-gray-200 p-12 text-center my-6">
    <div className="inline-block animate-spin rounded-full h-8 w-8 border-b-2 border-ifpb-teal mb-4"></div>
    <p className="text-sm font-medium text-gray-600">{mensagem}</p>
  </div>
);

const CardErroEstudante: React.FC<{ mensagem: string; onVoltar: () => void }> = ({
  mensagem,
  onVoltar,
}) => (
  <div className="bg-white rounded-lg shadow-sm border border-red-200 p-10 text-center max-w-lg mx-auto my-6 space-y-4">
    <div className="p-3 bg-red-50 rounded-full w-12 h-12 flex items-center justify-center mx-auto text-red-600">
      <AlertTriangle className="w-6 h-6" />
    </div>
    <h3 className="text-base font-bold text-gray-900">Não foi possível abrir o prontuário</h3>
    <p className="text-sm text-gray-600">{mensagem}</p>
    <button
      type="button"
      onClick={onVoltar}
      className="inline-flex items-center gap-2 px-4 py-2 text-sm font-semibold text-white bg-ifpb-teal hover:bg-ifpb-tealHover rounded-md shadow-sm transition-colors cursor-pointer"
    >
      <Users className="w-4 h-4" />
      Voltar para Gestão de Estudantes
    </button>
  </div>
);

const AppConteudo: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { autenticado, podeGerirAtas } = useAuth();

  const matchProntuario = useMatch('/estudantes/:id/prontuario');
  const matchEstudo = useMatch('/estudantes/:id/estudo-de-caso');
  const matchPei = useMatch('/estudantes/:id/pei');
  const matchPea = useMatch('/estudantes/:id/pea');
  const matchPlanoAcao = useMatch('/estudantes/:id/plano-de-acao');
  const routeAlunoId =
    matchProntuario?.params?.id ??
    matchEstudo?.params?.id ??
    matchPei?.params?.id ??
    matchPea?.params?.id ??
    matchPlanoAcao?.params?.id ??
    null;

  const [alunoSelecionado, setAlunoSelecionado] = useState<Aluno | null>(null);
  const [indicadores, setIndicadores] = useState<IndicadorReutilizavel[]>([]);
  const [estudoAtual, setEstudoAtual] = useState<EstudoDeCasoResponseDTO | null>(null);
  const [estudosDoAluno, setEstudosDoAluno] = useState<EstudoDeCasoResponseDTO[]>([]);
  const [estudoEmFocoId, setEstudoEmFocoId] = useState<string | null>(null);
  const [iniciandoNovaVersao, setIniciandoNovaVersao] = useState<boolean>(false);
  const [peiAtual, setPeiAtual] = useState<PeiResponseDTO | null>(null);
  const [peaAtual, setPeaAtual] = useState<PeaResponseDTO | null>(null);
  const [peasDoAluno, setPeasDoAluno] = useState<PeaResponseDTO[]>([]);
  const [planosAcaoDoAluno, setPlanosAcaoDoAluno] = useState<PlanoAcaoResponseDTO[]>([]);
  const [planoAcaoEmFocoId, setPlanoAcaoEmFocoId] = useState<string | null>(null);
  const [raisDoAluno, setRaisDoAluno] = useState<RaiResponseDTO[]>([]);
  const [raiEmFocoId, setRaiEmFocoId] = useState<string | null>(null);
  const [loadingRai, setLoadingRai] = useState<boolean>(false);
  const [isLoading, setIsLoading] = useState<boolean>(false);
  const [carregandoEstudo, setCarregandoEstudo] = useState<boolean>(false);
  const [loadingPei, setLoadingPei] = useState<boolean>(false);
  const [loadingPea, setLoadingPea] = useState<boolean>(false);
  const [loadingPlanoAcao, setLoadingPlanoAcao] = useState<boolean>(false);
  const [toasts, setToasts] = useState<ToastMessage[]>([]);
  const [termoBusca, setTermoBusca] = useState<string>('');
  const [header, setHeader] = useState<AlunoHeaderData | null>(null);
  const [timeline, setTimeline] = useState<TimelineEventDTO[]>([]);
  const [atendimentosPorId, setAtendimentosPorId] = useState<Record<string, NovoAtendimentoResponseDTO>>({});
  const [atasDoAluno, setAtasDoAluno] = useState<AtaReuniaoResponseDTO[]>([]);
  const [atasPorId, setAtasPorId] = useState<Record<string, AtaReuniaoResponseDTO>>({});
  const [ataEmEdicao, setAtaEmEdicao] = useState<AtaReuniaoResponseDTO | null>(null);
  const [ataAberta, setAtaAberta] = useState<{
    id: string;
    modo: 'DETALHE' | 'TERMO';
  } | null>(null);
  const [loadingHeader, setLoadingHeader] = useState<boolean>(false);
  const [loadingTimeline, setLoadingTimeline] = useState<boolean>(false);
  const [loadingAtas, setLoadingAtas] = useState<boolean>(false);
  const [errorHeader, setErrorHeader] = useState<string | null>(null);
  const [errorTimeline, setErrorTimeline] = useState<string | null>(null);
  const [errorAtas, setErrorAtas] = useState<string | null>(null);
  const [erroAlunoRota, setErroAlunoRota] = useState<string | null>(null);
  const [revisaoProntuario, setRevisaoProntuario] = useState<number>(0);
  const [modalAtivo, setModalAtivo] = useState<ProntuarioModalTipo>(null);

  // Evita toasts duplicados decorrentes do StrictMode em desenvolvimento
  const ultimosToastsRef = useRef<Map<string, number>>(new Map());
  const ultimoAlunoCarregadoRef = useRef<string | null>(null);
  const alunoSelecionadoRef = useRef<Aluno | null>(null);
  const pathnameRef = useRef<string>(location.pathname);

  useEffect(() => {
    pathnameRef.current = location.pathname;
  }, [location.pathname]);

  const removerToast = useCallback((id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const adicionarToast = useCallback((tipo: 'sucesso' | 'erro' | 'alerta', titulo: string, mensagem: string) => {
    const chave = `${tipo}|${titulo}|${mensagem}`;
    const agora = Date.now();
    const ultimo = ultimosToastsRef.current.get(chave);
    if (ultimo && agora - ultimo < 1000) {
      return;
    }
    ultimosToastsRef.current.set(chave, agora);

    const id = `toast-${agora}-${Math.random()}`;
    setToasts((prev) => [...prev, { id, tipo, titulo, mensagem }]);
    setTimeout(() => {
      removerToast(id);
    }, 5000);
  }, [removerToast]);

  // Aplica a lista de estudos: versões (mais recente primeiro) e estudo vigente segundo o backend
  const aplicarEstudos = useCallback((estudos: EstudoDeCasoResponseDTO[]) => {
    setEstudosDoAluno(ordenarPorVersaoDesc(estudos));
    setEstudoAtual(estudos.length > 0 ? estudos[0] : null);
  }, []);

  const carregarEstudosDoAluno = useCallback(async (alunoId: string, signal?: AbortSignal) => {
    setCarregandoEstudo(true);
    try {
      const estudos = await EstudoDeCasoService.listarPorAluno(alunoId, signal);
      if (signal?.aborted) return;
      aplicarEstudos(estudos ?? []);
    } catch (e: unknown) {
      if (signal?.aborted) return;
      console.error('Erro ao buscar estudos do aluno:', e);
      setEstudoAtual(null);
      setEstudosDoAluno([]);
    } finally {
      if (!signal?.aborted) setCarregandoEstudo(false);
    }
  }, [aplicarEstudos]);

  // Recarrega as versões sem exibir o loading de tela (preserva o formulário montado).
  // Garante que o backend (que encerra a versão ATIVO anterior) seja a fonte da verdade (TA2.4).
  const sincronizarEstudos = useCallback(
    async (alunoId: string, focar?: EstudoDeCasoResponseDTO) => {
      if (focar) {
        setEstudoEmFocoId(focar.id);
        setIniciandoNovaVersao(false);
      }
      try {
        aplicarEstudos(await EstudoDeCasoService.listarPorAluno(alunoId));
      } catch (e: unknown) {
        console.error('Erro ao sincronizar versões do estudo:', e);
        if (focar) {
          setEstudoAtual(focar);
          setEstudosDoAluno((prev) =>
            ordenarPorVersaoDesc([...prev.filter((estudo) => estudo.id !== focar.id), focar])
          );
        }
      }
    },
    [aplicarEstudos]
  );

  const carregarPeiDoAluno = useCallback(async (alunoId: string, signal?: AbortSignal) => {
    setLoadingPei(true);
    try {
      const peis = await PeiService.listarPorAluno(alunoId, signal);
      if (signal?.aborted) return;
      setPeiAtual(peis.length > 0 ? peis[0] : null);
    } catch (e: unknown) {
      if (signal?.aborted) return;
      console.error('Erro ao buscar PEI do aluno:', e);
      setPeiAtual(null);
    } finally {
      if (!signal?.aborted) setLoadingPei(false);
    }
  }, []);

  const carregarPeaDoAluno = useCallback(async (alunoId: string, signal?: AbortSignal) => {
    setLoadingPea(true);
    try {
      const peas = await PeaService.listarPorAluno(alunoId, signal);
      if (signal?.aborted) return;
      setPeasDoAluno(peas);
      setPeaAtual(peas.length > 0 ? peas[0] : null);
    } catch (erro: unknown) {
      if (signal?.aborted) return;
      console.error('Erro ao buscar PEA do aluno:', erro);
      setPeasDoAluno([]);
      setPeaAtual(null);
      if (pathnameRef.current.endsWith('/pea')) {
        const prob = erro as Partial<ProblemDetailRFC9457>;
        adicionarToast(
          'erro',
          prob?.title || 'Erro ao carregar PEA',
          prob?.detail || 'Não foi possível consultar os planos do aluno.'
        );
      }
    } finally {
      if (!signal?.aborted) setLoadingPea(false);
    }
  }, [adicionarToast]);

  const carregarPlanosAcaoDoAluno = useCallback(async (alunoId: string, signal?: AbortSignal) => {
    setLoadingPlanoAcao(true);
    try {
      const planos = await PlanoAcaoService.listarPorAluno(alunoId, signal);
      if (signal?.aborted) return;
      setPlanosAcaoDoAluno(planos);
      setPlanoAcaoEmFocoId((prev) =>
        prev === '__novo__' || (prev && planos.some((p) => p.id === prev))
          ? prev
          : (planos[0]?.id ?? null)
      );
    } catch (erro: unknown) {
      if (signal?.aborted) return;
      console.error('Erro ao buscar Planos de Ação do aluno:', erro);
      setPlanosAcaoDoAluno([]);
      setPlanoAcaoEmFocoId(null);
      if (pathnameRef.current.endsWith('/plano-de-acao')) {
        const prob = erro as Partial<ProblemDetailRFC9457>;
        adicionarToast(
          'erro',
          prob?.title || 'Erro ao carregar Plano de Ação',
          prob?.detail || 'Não foi possível consultar os planos de ação do aluno.'
        );
      }
    } finally {
      if (!signal?.aborted) setLoadingPlanoAcao(false);
    }
  }, [adicionarToast]);

  const carregarRaisDoAluno = useCallback(async (alunoId: string, signal?: AbortSignal) => {
    setLoadingRai(true);
    try {
      const rais = await RaiService.listarPorAluno(alunoId, signal);
      if (signal?.aborted) return;
      const ordenados = [...rais].reverse();
      setRaisDoAluno(ordenados);
      setRaiEmFocoId((prev) =>
        prev === '__novo__' || (prev && ordenados.some((r) => r.id === prev))
          ? prev
          : (ordenados[0]?.id ?? null)
      );
    } catch (erro: unknown) {
      if (signal?.aborted) return;
      console.error('Erro ao buscar RAIs do aluno:', erro);
      setRaisDoAluno([]);
      setRaiEmFocoId(null);
    } finally {
      if (!signal?.aborted) setLoadingRai(false);
    }
  }, []);

  const carregarHeader = useCallback(async (alunoId: string, signal?: AbortSignal) => {
    setLoadingHeader(true);
    setErrorHeader(null);
    setErroAlunoRota(null);
    try {
      const estudante = await GestaoEstudantesService.buscarPorId(alunoId, signal);
      if (signal?.aborted) return;
      const resumo = resumoParaAluno(estudante);
      alunoSelecionadoRef.current = resumo;
      ultimoAlunoCarregadoRef.current = estudante.id;
      setAlunoSelecionado(resumo);
      setHeader(estudanteParaHeader(estudante));
    } catch (e: unknown) {
      if (signal?.aborted) return;
      console.error('Erro ao carregar header do aluno:', e);
      const err = e as { message?: string; status?: number };
      const msg = err?.message || 'Erro ao carregar dados do estudante.';
      setErrorHeader(msg);
      if (err?.status === 404 || alunoSelecionadoRef.current?.id !== alunoId) {
        alunoSelecionadoRef.current = null;
        ultimoAlunoCarregadoRef.current = null;
        setHeader(null);
        setErroAlunoRota(msg);
        setAlunoSelecionado(null);
      }
    } finally {
      if (!signal?.aborted) setLoadingHeader(false);
    }
  }, []);

  const carregarTimeline = useCallback(async (alunoId: string, signal?: AbortSignal) => {
    setLoadingTimeline(true);
    setErrorTimeline(null);
    try {
      // Linha do Tempo + detalhes dos atendimentos (autor/criadoEm) em paralelo: o selo de edição
      // (TA4.4) depende dos detalhes, mas uma falha nessa segunda chamada não deve derrubar a timeline.
      const [data, atendimentos] = await Promise.all([
        getTimeline(alunoId, signal),
        ProntuarioService.listarAtendimentosPorAluno(alunoId, signal).catch((e: unknown) => {
          if (isAbortError(e) || signal?.aborted) throw e;
          console.warn('Não foi possível carregar os detalhes dos atendimentos:', e);
          return [] as NovoAtendimentoResponseDTO[];
        }),
      ]);
      if (signal?.aborted) return;
      setTimeline(data || []);
      setAtendimentosPorId(Object.fromEntries((atendimentos || []).map((a) => [a.id, a])));
    } catch (e: unknown) {
      if (signal?.aborted) return;
      console.error('Erro ao carregar linha do tempo:', e);
      const prob = e as Partial<ProblemDetailRFC9457> & { message?: string };
      setErrorTimeline(
        prob?.detail ||
          prob?.title ||
          (typeof prob?.message === 'string' ? prob.message : null) ||
          'Erro ao carregar linha do tempo'
      );
      setTimeline([]);
      setAtendimentosPorId({});
    } finally {
      if (!signal?.aborted) setLoadingTimeline(false);
    }
  }, []);

  const carregarAtas = useCallback(async (alunoId: string, signal?: AbortSignal) => {
    if (!podeGerirAtas) {
      setAtasDoAluno([]);
      setAtasPorId({});
      setErrorAtas(null);
      setLoadingAtas(false);
      return;
    }
    setLoadingAtas(true);
    setErrorAtas(null);
    try {
      const atas = await AtaService.listarPorAluno(alunoId, signal);
      if (signal?.aborted) return;
      setAtasDoAluno(atas || []);
      setAtasPorId(Object.fromEntries((atas || []).map((ata) => [ata.id, ata])));
    } catch (e: unknown) {
      if (signal?.aborted) return;
      console.error('Erro ao carregar atas de reunião:', e);
      const prob = e as Partial<ProblemDetailRFC9457> & { message?: string };
      setErrorAtas(
        prob?.detail ||
          prob?.title ||
          (typeof prob?.message === 'string' ? prob.message : null) ||
          'Erro ao carregar atas de reunião'
      );
      setAtasDoAluno([]);
      setAtasPorId({});
    } finally {
      if (!signal?.aborted) setLoadingAtas(false);
    }
  }, [podeGerirAtas]);

  // Carrega catálogo de indicadores ao autenticar
  useEffect(() => {
    if (!autenticado) return;

    const controlador = new AbortController();
    GestaoEstudantesService.listarTags(controlador.signal)
      .then((tags) => {
        if (controlador.signal.aborted) return;
        setIndicadores(
          tags.map((t) => ({
            id: t.id ?? '',
            nome: t.nome,
            descricao: t.descricao ?? '',
          }))
        );
      })
      .catch((e) => {
        if (controlador.signal.aborted) return;
        console.error('Erro ao listar tags de indicadores do banco:', e);
      });

    return () => {
      controlador.abort();
    };
  }, [autenticado]);

  // Carrega ou recarrega o prontuário sempre que entrar em uma rota de estudante (inclusive mesmo ID em foco ou F5 - TA12.3)
  useEffect(() => {
    if (!autenticado) {
      ultimoAlunoCarregadoRef.current = null;
      return;
    }
    if (!routeAlunoId) return;

    const controlador = new AbortController();
    const { signal } = controlador;
    const mudouAluno = ultimoAlunoCarregadoRef.current !== routeAlunoId;
    ultimoAlunoCarregadoRef.current = routeAlunoId;

    const carregarProntuario = async () => {
      // Recarga completa: volta o foco para a versão mais recente do Estudo de Caso
      setEstudoEmFocoId(null);
      setIniciandoNovaVersao(false);

      if (mudouAluno) {
        alunoSelecionadoRef.current = null;
        setAlunoSelecionado(null);
        setEstudoAtual(null);
        setEstudosDoAluno([]);
        setPeiAtual(null);
        setPeaAtual(null);
        setPeasDoAluno([]);
        setPlanosAcaoDoAluno([]);
        setPlanoAcaoEmFocoId(null);
        setRaisDoAluno([]);
        setRaiEmFocoId(null);
        setHeader(null);
        setTimeline([]);
        setAtendimentosPorId({});
        setAtasDoAluno([]);
        setAtasPorId({});
        setAtaEmEdicao(null);
        setAtaAberta(null);
      }

      await Promise.all([
        carregarHeader(routeAlunoId, signal),
        carregarEstudosDoAluno(routeAlunoId, signal),
        carregarPeiDoAluno(routeAlunoId, signal),
        carregarPeaDoAluno(routeAlunoId, signal),
        carregarPlanosAcaoDoAluno(routeAlunoId, signal),
        carregarRaisDoAluno(routeAlunoId, signal),
        carregarTimeline(routeAlunoId, signal),
        carregarAtas(routeAlunoId, signal),
      ]);
    };

    void carregarProntuario();

    return () => {
      controlador.abort();
    };
  }, [
    autenticado,
    routeAlunoId,
    revisaoProntuario,
    carregarHeader,
    carregarEstudosDoAluno,
    carregarPeiDoAluno,
    carregarPeaDoAluno,
    carregarPlanosAcaoDoAluno,
    carregarRaisDoAluno,
    carregarTimeline,
    carregarAtas,
  ]);

  const irParaProntuario = useCallback(
    (alunoId: string) => navigate(`/estudantes/${alunoId}/prontuario`),
    [navigate]
  );

  const handleSalvarPei = async (dados: DadosFormularioPei) => {
    if (!alunoSelecionado) return;
    setIsLoading(true);
    try {
      const payload = {
        semestreAno: dados.semestreAno.trim(),
        historicoEstudante: dados.historicoEstudante.trim(),
        necessidadesEspecificas: dados.necessidadesEspecificas.trim(),
        habilidadesInteresses: dados.habilidadesInteresses.trim(),
        dificuldadesApresentadas: dados.dificuldadesApresentadas.trim(),
        propostasAdaptacoes: dados.propostasAdaptacoes.trim(),
        assinaturaClai: dados.assinaturaClai?.trim() || null,
        assinaturaSetorPedagogico: dados.assinaturaSetorPedagogico?.trim() || null,
        assinaturaCoordenadorCurso: dados.assinaturaCoordenadorCurso?.trim() || null,
        assinaturaEstudanteResponsavel: dados.assinaturaEstudanteResponsavel?.trim() || null,
        assinaturasDocentes: dados.assinaturasDocentes ?? [],
      };
      let resultado: PeiResponseDTO;
      if (peiAtual) {
        resultado = await PeiService.atualizar(peiAtual.id, payload);
      } else {
        const acomp = await PeiService.buscarAcompanhamentoPorAluno(alunoSelecionado.id);
        resultado = await PeiService.criar({
          acompanhamentoId: acomp.id,
          ...payload,
        });
      }
      setPeiAtual(resultado);
      await carregarTimeline(alunoSelecionado.id);
      irParaProntuario(alunoSelecionado.id);
      adicionarToast('sucesso', 'PEI Salvo com Sucesso', 'O Plano Educacional Individualizado foi registrado.');
    } catch (err: unknown) {
      const prob = err as Partial<ProblemDetailRFC9457>;
      adicionarToast('erro', prob?.title || 'Falha ao Salvar PEI', prob?.detail || 'Não foi possível salvar o PEI.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleSalvarPea = async (dados: DadosFormularioPea) => {
    if (!alunoSelecionado) return;
    setIsLoading(true);

    try {
      const peiId = dados.peiId || peiAtual?.id || null;
      const disciplinaId = dados.disciplinaId ? dados.disciplinaId.trim() : null;
      const componenteCurricular = dados.componenteCurricular.trim();
      const semestreAno = dados.semestreAno.trim();
      const docente = dados.docente.trim();
      const objetivoGeral = dados.objetivoGeral.trim();
      const objetivosEspecificos = dados.objetivosEspecificos.trim();
      const conteudosProgramaticos = dados.conteudosProgramaticos.trim();
      const metodologia = dados.metodologia.trim();
      const avaliacao = dados.avaliacao.trim();
      const bibliografiaBasica = dados.bibliografiaBasica.trim();
      const bibliografiaComplementar = dados.bibliografiaComplementar.trim();
      const assinaturaDocente = dados.assinaturaDocente?.trim() || null;
      const dataAssinatura = dados.dataAssinatura?.trim() || null;

      let resultado: PeaResponseDTO;

      if (peaAtual) {
        resultado = await PeaService.atualizar(
          peaAtual.id,
          {
            peiId,
            disciplinaId,
            componenteCurricular,
            semestreAno,
            docente,
            objetivoGeral,
            objetivosEspecificos,
            conteudosProgramaticos,
            metodologia,
            avaliacao,
            bibliografiaBasica,
            bibliografiaComplementar,
            assinaturaDocente,
            dataAssinatura,
          }
        );
      } else {
        let acompanhamentoId = peiAtual?.acompanhamentoId || peasDoAluno[0]?.acompanhamentoId;
        if (!acompanhamentoId) {
          const acomp = await PeiService.buscarAcompanhamentoPorAluno(alunoSelecionado.id);
          acompanhamentoId = acomp.id;
        }

        if (!acompanhamentoId) {
          adicionarToast(
            'erro',
            'Acompanhamento não encontrado',
            'Este estudante ainda não possui um acompanhamento ativo.'
          );
          return;
        }

        resultado = await PeaService.criar({
          acompanhamentoId,
          peiId,
          disciplinaId,
          componenteCurricular,
          semestreAno,
          docente,
          objetivoGeral,
          objetivosEspecificos,
          conteudosProgramaticos,
          metodologia,
          avaliacao,
          bibliografiaBasica,
          bibliografiaComplementar,
          assinaturaDocente,
          dataAssinatura,
        });
      }

      setPeaAtual(resultado);
      await carregarTimeline(alunoSelecionado.id);
      await carregarPeaDoAluno(alunoSelecionado.id);

      irParaProntuario(alunoSelecionado.id);

      adicionarToast(
        'sucesso',
        'PEA salvo com sucesso',
        'O Plano de Ensino Adaptado foi registrado.'
      );
    } catch (erro: unknown) {
      const prob = erro as Partial<ProblemDetailRFC9457>;
      const titulo =
        prob?.status === 409 || prob?.title === 'Conflito de Recursos'
          ? 'Conflito no PEA'
          : (prob?.title || 'Erro ao salvar PEA');
      adicionarToast(
        'erro',
        titulo,
        prob?.detail || 'Não foi possível salvar o PEA.'
      );
      throw erro;
    } finally {
      setIsLoading(false);
    }
  };

  // Persiste o formulário: atualiza a versão em foco ou cria o primeiro estudo / uma nova versão (TA2.4)
  const persistirEstudo = (
    alunoId: string,
    payload: EstudoDeCasoUpdateDTO
  ): Promise<EstudoDeCasoResponseDTO> => {
    if (estudoEmFoco) return EstudoDeCasoService.atualizar(estudoEmFoco.id, payload);
    const novo = { alunoId, ...payload };
    return iniciandoNovaVersao
      ? EstudoDeCasoService.criarNovaAvaliacao(novo)
      : EstudoDeCasoService.criar(novo);
  };

  // Ação: Salvar Rascunho
  const handleSalvarRascunho = async (dados: DadosFormularioEstudo) => {
    if (!alunoSelecionado) return;
    if (estudoEmFoco && ehEstudoConcluido(estudoEmFoco)) {
      adicionarToast(
        'erro',
        'Operação Não Permitida',
        'Não é permitido reverter um Estudo de Caso concluído para Rascunho. Utilize "Reabrir Estudo de Caso".'
      );
      return;
    }
    setIsLoading(true);
    try {
      const resultado = await persistirEstudo(alunoSelecionado.id, {
        status: 'RASCUNHO',
        diagnosticoInicial: dados.diagnostico.trim(),
        historico: dados.historico.trim(),
        indicadoresIds: dados.indicadoresIds,
      });

      await sincronizarEstudos(alunoSelecionado.id, resultado);
      await carregarTimeline(alunoSelecionado.id);
      adicionarToast(
        'sucesso',
        'Rascunho Salvo com Sucesso',
        'As informações parciais do Estudo de Caso foram armazenadas com segurança.'
      );
    } catch (err: unknown) {
      const prob = err as Partial<ProblemDetailRFC9457>;
      adicionarToast(
        'erro',
        prob?.title || 'Falha ao Salvar Rascunho',
        prob?.detail || 'Não foi possível salvar o rascunho.'
      );
    } finally {
      setIsLoading(false);
    }
  };

  // Ação: Concluir Estudo de Caso (Após validação de front TA2.3)
  const handleConcluir = async (dados: DadosFormularioEstudo) => {
    if (!alunoSelecionado) return;
    if (estudoEmFoco && ehEstudoConcluido(estudoEmFoco)) {
      adicionarToast(
        'erro',
        'Operação Não Permitida',
        'Não é permitido alterar um Estudo de Caso já concluído. Utilize "Reabrir Estudo de Caso".'
      );
      return;
    }
    setIsLoading(true);
    try {
      // A versão vigente concluída é ATIVO; versões substituídas são encerradas pelo backend (TA2.4).
      const resultado = await persistirEstudo(alunoSelecionado.id, {
        status: 'ATIVO',
        diagnosticoInicial: dados.diagnostico.trim(),
        historico: dados.historico.trim(),
        indicadoresIds: dados.indicadoresIds,
      });

      await sincronizarEstudos(alunoSelecionado.id, resultado);
      await carregarTimeline(alunoSelecionado.id);
      irParaProntuario(alunoSelecionado.id);
      adicionarToast(
        'sucesso',
        'Estudo de Caso Concluído!',
        'Documento finalizado com sucesso. O aluno agora está liberado para criação do Plano de Ação.'
      );
    } catch (err: unknown) {
      const prob = err as Partial<ProblemDetailRFC9457>;
      adicionarToast(
        'erro',
        prob?.title || 'Falha ao Concluir',
        prob?.detail || 'Ocorreu um erro ao concluir o estudo de caso.'
      );
    } finally {
      setIsLoading(false);
    }
  };

  // Ação: Reabrir Estudo de Caso concluído (TA2.2) - volta para RASCUNHO com auditoria
  const handleReabrirEstudo = async (estudoId: string) => {
    if (!alunoSelecionado) return;
    setIsLoading(true);
    try {
      const resultado = await EstudoDeCasoService.reabrir(estudoId);
      await sincronizarEstudos(alunoSelecionado.id, resultado);
      await carregarTimeline(alunoSelecionado.id);
      adicionarToast(
        'sucesso',
        'Estudo de Caso Reaberto',
        'O estudo voltou para Rascunho e a reabertura foi registrada na auditoria.'
      );
    } catch (err: unknown) {
      const prob = err as Partial<ProblemDetailRFC9457>;
      adicionarToast(
        'erro',
        prob?.title || 'Falha ao Reabrir',
        prob?.detail || 'Não foi possível reabrir o Estudo de Caso.'
      );
    } finally {
      setIsLoading(false);
    }
  };

  // Ação: Descartar Rascunho (DELETE)
  const handleExcluirRascunho = async () => {
    if (!estudoEmFoco || !alunoSelecionado) return;

    setIsLoading(true);
    try {
      await EstudoDeCasoService.excluir(estudoEmFoco.id);
      setEstudoEmFocoId(null);
      await sincronizarEstudos(alunoSelecionado.id);
      await carregarTimeline(alunoSelecionado.id);
      irParaProntuario(alunoSelecionado.id);
      adicionarToast(
        'sucesso',
        'Rascunho Descartado',
        'O rascunho foi removido. As versões anteriores do estudo foram preservadas.'
      );
    } catch (err: unknown) {
      const prob = err as Partial<ProblemDetailRFC9457>;
      adicionarToast(
        'erro',
        prob?.title || 'Falha ao Excluir',
        prob?.detail || 'Não foi possível excluir o rascunho.'
      );
    } finally {
      setIsLoading(false);
    }
  };

  const estudoConcluidoParaPlanoAcao =
    estudosDoAluno.some(ehEstudoConcluido) || (!!estudoAtual && ehEstudoConcluido(estudoAtual));

  const planoAcaoEmFoco: PlanoAcaoResponseDTO | null =
    planoAcaoEmFocoId === '__novo__'
      ? null
      : (planosAcaoDoAluno.find((p) => p.id === planoAcaoEmFocoId) ?? planosAcaoDoAluno[0] ?? null);

  const raiEmFoco: RaiResponseDTO | null =
    raiEmFocoId === '__novo__'
      ? null
      : (raisDoAluno.find((r) => r.id === raiEmFocoId) ?? raisDoAluno[0] ?? null);

  const handleSalvarRai = async (dados: RaiRequestDTO) => {
    if (!alunoSelecionado) return;
    setIsLoading(true);
    try {
      let resultado: RaiResponseDTO;
      if (raiEmFoco) {
        resultado = await RaiService.atualizar(raiEmFoco.id, dados);
        setRaisDoAluno((prev) =>
          prev.map((item) => (item.id === resultado.id ? resultado : item))
        );
      } else {
        resultado = await RaiService.emitir(dados);
        setRaisDoAluno((prev) => [resultado, ...prev]);
      }
      setRaiEmFocoId(resultado.id);
      await carregarTimeline(alunoSelecionado.id);
      adicionarToast(
        'sucesso',
        raiEmFoco ? 'RAI Atualizado' : 'RAI Emitido',
        `${resultado.tipoRelatorio} (${resultado.componenteCurricular || `${resultado.bimestre}º bimestre`}) salvo com sucesso.`
      );
    } catch (err: unknown) {
      const prob = err as Partial<ProblemDetailRFC9457>;
      adicionarToast(
        'erro',
        prob?.title || 'Falha ao Salvar RAI',
        prob?.detail || 'Não foi possível salvar o Relatório de Acompanhamento Individualizado.'
      );
      throw err;
    } finally {
      setIsLoading(false);
    }
  };

  const handleExcluirRai = async (raiId: string) => {
    if (!alunoSelecionado) return;
    setIsLoading(true);
    try {
      await RaiService.excluir(raiId);
      const restantes = raisDoAluno.filter((r) => r.id !== raiId);
      setRaisDoAluno(restantes);
      setRaiEmFocoId(restantes[0]?.id ?? '__novo__');
      await carregarTimeline(alunoSelecionado.id);
      adicionarToast('sucesso', 'Relatório Excluído', 'O RAI foi removido com sucesso.');
    } catch (err: unknown) {
      const prob = err as Partial<ProblemDetailRFC9457>;
      adicionarToast('erro', prob?.title || 'Erro ao Excluir RAI', prob?.detail || 'Não foi possível excluir o relatório.');
    } finally {
      setIsLoading(false);
    }
  };

  const handleCriarPlanoAcao = () => {
    if (!alunoSelecionado) return;
    if (!estudoConcluidoParaPlanoAcao) {
      adicionarToast(
        'alerta',
        'Plano de Ação Bloqueado',
        'É necessário concluir o Estudo de Caso antes de criar ou editar o Plano de Ação.'
      );
      return;
    }
    setPlanoAcaoEmFocoId(planosAcaoDoAluno[0]?.id ?? '__novo__');
    navigate(`/estudantes/${alunoSelecionado.id}/plano-de-acao`);
  };

  const handleSalvarPlanoAcao = async (dados: DadosFormularioPlanoAcao) => {
    if (!alunoSelecionado) return;
    setIsLoading(true);
    try {
      const payload = {
        periodoLetivo: dados.periodoLetivo.trim() || null,
        periodoIngresso: dados.periodoIngresso.trim() || null,
        dataNascimento: dados.dataNascimento.trim() || null,
        telefoneEstudante: dados.telefoneEstudante.trim() || null,
        emailEstudante: dados.emailEstudante.trim() || null,
        nomeResponsavel: dados.nomeResponsavel.trim() || null,
        grauParentescoResponsavel: dados.grauParentescoResponsavel.trim() || null,
        telefoneResponsavel: dados.telefoneResponsavel.trim() || null,
        emailResponsavel: dados.emailResponsavel.trim() || null,
        possuiComorbidade: dados.possuiComorbidade,
        comorbidadeDetalhes: dados.comorbidadeDetalhes.trim() || null,
        usaMedicacaoContinua: dados.usaMedicacaoContinua,
        medicacaoDetalhes: dados.medicacaoDetalhes.trim() || null,
        frequentaServicosApoio: dados.frequentaServicosApoio,
        servicosApoioDetalhes: dados.servicosApoioDetalhes.trim() || null,
        apresentouDocumentosComprobatorios: dados.apresentouDocumentosComprobatorios,
        documentosComprobatoriosDetalhes: dados.documentosComprobatoriosDetalhes.trim() || null,
        identificacaoNecessidadesEspecificas: dados.identificacaoNecessidadesEspecificas.trim() || null,
        relatoPercursoEducacional: dados.relatoPercursoEducacional.trim() || null,
        demandasIdentificadas: dados.demandasIdentificadas.trim(),
        propostasIntervencao: dados.propostasIntervencao.trim(),
        assinaturaCoordenadorClai: dados.assinaturaCoordenadorClai.trim() || null,
        dataAssinatura: dados.dataAssinatura.trim() || null,
      };

      let resultado: PlanoAcaoResponseDTO;
      if (planoAcaoEmFoco) {
        resultado = await PlanoAcaoService.atualizar(planoAcaoEmFoco.id, payload);
        setPlanosAcaoDoAluno((prev) =>
          prev.map((item) => (item.id === resultado.id ? resultado : item))
        );
      } else {
        let acompanhamentoId =
          peiAtual?.acompanhamentoId ||
          peasDoAluno[0]?.acompanhamentoId ||
          planosAcaoDoAluno[0]?.acompanhamentoId;
        if (!acompanhamentoId) {
          const acomp = await PlanoAcaoService.buscarAcompanhamentoPorAluno(alunoSelecionado.id);
          acompanhamentoId = acomp.id;
        }
        resultado = await PlanoAcaoService.criar({
          acompanhamentoId,
          ...payload,
        });
        setPlanosAcaoDoAluno((prev) => [resultado, ...prev]);
      }

      setPlanoAcaoEmFocoId(resultado.id);
      await carregarTimeline(alunoSelecionado.id);
      const referencia = resultado.periodoLetivo || 'Anexo II';
      adicionarToast(
        'sucesso',
        planoAcaoEmFoco ? 'Plano de Ação Atualizado' : 'Plano de Ação Criado',
        `Plano de Ação da CLAI (${referencia}) salvo com sucesso.`
      );
    } catch (err: unknown) {
      const prob = err as Partial<ProblemDetailRFC9457>;
      adicionarToast(
        'erro',
        prob?.title || 'Falha ao Salvar Plano de Ação',
        prob?.detail || 'Não foi possível salvar o Plano de Ação.'
      );
      throw err;
    } finally {
      setIsLoading(false);
    }
  };

  const handleExcluirPlanoAcao = async (planoId: string) => {
    if (!alunoSelecionado) return;
    setIsLoading(true);
    try {
      await PlanoAcaoService.excluir(planoId);
      const restantes = planosAcaoDoAluno.filter((item) => item.id !== planoId);
      setPlanosAcaoDoAluno(restantes);
      setPlanoAcaoEmFocoId(restantes[0]?.id ?? '__novo__');
      await carregarTimeline(alunoSelecionado.id);
      adicionarToast(
        'sucesso',
        'Plano de Ação Excluído',
        'O registro foi removido com sucesso.'
      );
    } catch (err: unknown) {
      const prob = err as Partial<ProblemDetailRFC9457>;
      adicionarToast(
        'erro',
        prob?.title || 'Falha ao Excluir Plano de Ação',
        prob?.detail || 'Não foi possível excluir o Plano de Ação.'
      );
      throw err;
    } finally {
      setIsLoading(false);
    }
  };

  // TA2.4: versões do Estudo de Caso (mais recente primeiro) e versão em foco no formulário
  const estudoMaisRecente = estudosDoAluno[0] ?? null;
  const estudoEmFoco: EstudoDeCasoResponseDTO | null = iniciandoNovaVersao
    ? null
    : (estudosDoAluno.find((e) => e.id === estudoEmFocoId) ?? estudoMaisRecente);
  const estudoMaisRecenteConcluido = !!estudoMaisRecente && ehEstudoConcluido(estudoMaisRecente);
  // Só a versão mais recente pode ser reaberta; versões anteriores ficam como histórico somente leitura
  const podeReabrirEstudoEmFoco =
    !!estudoEmFoco && ehEstudoConcluido(estudoEmFoco) && estudoEmFoco.id === estudoMaisRecente?.id;
  const podeIniciarNovaAvaliacao = !iniciandoNovaVersao && estudoMaisRecenteConcluido;

  const handleSelecionarVersao = (estudoId: string) => {
    setIniciandoNovaVersao(false);
    setEstudoEmFocoId(estudoId);
  };

  const handleIniciarNovaAvaliacao = () => {
    if (!estudoMaisRecenteConcluido) {
      adicionarToast(
        'alerta',
        'Nova Avaliação Indisponível',
        'Conclua o Estudo de Caso em andamento antes de iniciar uma nova avaliação.'
      );
      return;
    }
    setIniciandoNovaVersao(true);
  };

  const handleCancelarNovaAvaliacao = () => {
    setIniciandoNovaVersao(false);
    setEstudoEmFocoId(estudoMaisRecente?.id ?? null);
  };

  const dificuldadesDoEstudo = estudoAtual
    ? indicadores.filter((ind) => (estudoAtual.indicadoresIds ?? []).includes(ind.id))
    : [];

  // Dados pré-carregados do aluno em foco para os modais (Ref. TA9.3)
  const alunoEmFoco: AlunoModalData = {
    id: alunoSelecionado?.id || '',
    nome: header?.nome || alunoSelecionado?.nome || 'Estudante',
    matricula: header?.matricula || alunoSelecionado?.matricula || '',
    curso: header?.curso || alunoSelecionado?.curso || 'Não informado',
    turma: header?.turma || alunoSelecionado?.turma || '',
  };

  // US12 / TA12.3: seleciona o aluno na listagem, atualiza imediatamente o cabeçalho
  // mesmo se o estudante já estava em foco e força recarga completa na rota parametrizada.
  const abrirProntuarioDaListagem = (estudante: EstudanteResumo) => {
    const mudouAluno = alunoSelecionadoRef.current?.id !== estudante.id;
    if (mudouAluno) {
      setEstudoAtual(null);
      setEstudosDoAluno([]);
      setEstudoEmFocoId(null);
      setIniciandoNovaVersao(false);
      setPeiAtual(null);
      setPeaAtual(null);
      setPeasDoAluno([]);
      setPlanosAcaoDoAluno([]);
      setPlanoAcaoEmFocoId(null);
      setTimeline([]);
      setAtendimentosPorId({});
      setAtasDoAluno([]);
      setAtasPorId({});
      setAtaEmEdicao(null);
      setAtaAberta(null);
    }
    setErroAlunoRota(null);
    setErrorHeader(null);
    setErrorTimeline(null);
    setErrorAtas(null);
    setLoadingHeader(true);
    setLoadingTimeline(true);
    setLoadingAtas(true);
    setCarregandoEstudo(true);
    setLoadingPei(true);
    setLoadingPea(true);
    setLoadingPlanoAcao(true);

    const resumo = resumoParaAluno(estudante);
    alunoSelecionadoRef.current = resumo;
    ultimoAlunoCarregadoRef.current = estudante.id;
    setAlunoSelecionado(resumo);
    setHeader(estudanteParaHeader(estudante));
    setRevisaoProntuario((v) => v + 1);
    navigate(`/estudantes/${estudante.id}/prontuario`);
  };

  const handleEstudanteSalvo = (estudante: EstudanteResumo) => {
    const mesmoEstudanteEmFoco =
      alunoSelecionadoRef.current?.id === estudante.id ||
      ultimoAlunoCarregadoRef.current === estudante.id;
    if (mesmoEstudanteEmFoco) {
      const resumo = resumoParaAluno(estudante);
      alunoSelecionadoRef.current = resumo;
      setAlunoSelecionado(resumo);
      setHeader(estudanteParaHeader(estudante));
      setRevisaoProntuario((v) => v + 1);
    }
  };

  const isLogin = location.pathname === '/' || location.pathname === '/login';

  const subTitle =
    location.pathname === '/inicio/admin'
      ? SUBTITULO_INICIO_POR_ROLE.ADMIN
      : location.pathname === '/inicio/coordenador'
      ? SUBTITULO_INICIO_POR_ROLE.COORDENADOR
      : location.pathname === '/inicio/psicopedagogo'
      ? SUBTITULO_INICIO_POR_ROLE.CLAI_PSICOPEDAGOGO
      : location.pathname === '/inicio/professor'
      ? SUBTITULO_INICIO_POR_ROLE.PROFESSOR
      : location.pathname === '/inicio/aluno-apoiador'
      ? SUBTITULO_INICIO_POR_ROLE.ALUNO_APOIADOR
      : location.pathname === '/admin/auditoria'
      ? 'Trilha de Auditoria'
      : location.pathname.startsWith('/cargos')
      ? 'Gestão de Cargos'
      : location.pathname.startsWith('/vinculos')
      ? 'Vínculos de Estudantes'
      : location.pathname.startsWith('/admin')
      ? 'Gestão de Acessos e Usuários'
      : location.pathname === '/estudantes/novo'
      ? 'Cadastro de Estudante'
      : location.pathname.startsWith('/estudantes/') && location.pathname.endsWith('/editar')
      ? 'Edição de Estudante'
      : location.pathname === '/estudantes'
      ? 'Gestão de Estudantes'
      : location.pathname === '/indicacoes/nova'
      ? 'Indicar Estudante'
      : location.pathname === '/adaptacao-dua'
      ? 'Adaptação DUA de Provas'
      : location.pathname === '/triagem'
      ? 'Triagem e Indicações'
      : location.pathname === '/dashboard'
      ? 'Dashboard de Alertas e Indicadores'
      : matchEstudo || location.pathname === '/estudo-de-caso'
      ? 'Formulário de Estudo de Caso'
      : matchPei || location.pathname === '/pei'
        ? 'Plano Educacional Individualizado (PEI)'
        : matchPea || location.pathname === '/pea'
          ? 'Plano de Ensino Adaptado (PEA)'
          : matchPlanoAcao || location.pathname === '/plano-de-acao'
            ? 'Plano de Ação (Anexo III)'
            : 'Ficha do Estudante';

  const rotasAplicacao = (
    <Routes>
      <Route path="/" element={<Login />} />
      <Route path="/login" element={<Login />} />
      <Route element={<RotaProtegida />}>
        {/* Telas iniciais dedicadas por cargo */}
        <Route path="/inicio" element={<RedirecionarParaInicioDoCargo />} />
        <Route
          path="/inicio/admin"
          element={
            <RotaInicioPorCargo rolePermitida="ADMIN">
              <InicioAdmin />
            </RotaInicioPorCargo>
          }
        />
        <Route
          path="/inicio/coordenador"
          element={
            <RotaInicioPorCargo rolePermitida="COORDENADOR">
              <InicioCoordenador />
            </RotaInicioPorCargo>
          }
        />
        <Route
          path="/inicio/psicopedagogo"
          element={
            <RotaInicioPorCargo rolePermitida="CLAI_PSICOPEDAGOGO">
              <InicioPsicopedagogo onAbrirProntuario={abrirProntuarioDaListagem} />
            </RotaInicioPorCargo>
          }
        />
        <Route
          path="/inicio/professor"
          element={
            <RotaInicioPorCargo rolePermitida="PROFESSOR">
              <InicioProfessor onAbrirProntuario={abrirProntuarioDaListagem} />
            </RotaInicioPorCargo>
          }
        />
        <Route
          path="/inicio/aluno-apoiador"
          element={
            <RotaInicioPorCargo rolePermitida="ALUNO_APOIADOR">
              <InicioAlunoApoiador onAbrirProntuario={abrirProntuarioDaListagem} />
            </RotaInicioPorCargo>
          }
        />

        <Route
          path="/admin/usuarios"
          element={<PainelAdminUsuarios onNotificar={adicionarToast} />}
        />
        <Route
          path="/cargos"
          element={<PainelCargos onNotificar={adicionarToast} />}
        />
        <Route
          path="/vinculos"
          element={<PainelVinculosEstudantes onNotificar={adicionarToast} />}
        />
        <Route path="/admin/auditoria" element={<PainelAdminAuditoria />} />
        <Route path="/admin" element={<Navigate to="/admin/usuarios" replace />} />
        <Route
          path="/estudantes"
          element={<AreaGestaoEstudantes onAbrirProntuario={abrirProntuarioDaListagem} />}
        />
        <Route
          path="/estudantes/novo"
          element={
            <FormularioEstudante
              onNotificar={adicionarToast}
              onEstudanteSalvo={handleEstudanteSalvo}
            />
          }
        />
        <Route
          path="/estudantes/:id/editar"
          element={
            <FormularioEstudante
              onNotificar={adicionarToast}
              onEstudanteSalvo={handleEstudanteSalvo}
            />
          }
        />
        <Route path="/estudantes/:id" element={<RedirecionarParaProntuario />} />

        {/* US 10: indicação de estudantes e painel de triagem da CLAI */}
        <Route path="/indicacoes/nova" element={<IndicarEstudante onNotificar={adicionarToast} />} />
        <Route path="/triagem" element={<TriagemIndicacoes onNotificar={adicionarToast} />} />
        <Route path="/indicacoes" element={<Navigate to="/triagem" replace />} />

        {/* US 07: envio de prova, preview editavel e download da adaptacao DUA */}
        <Route path="/adaptacao-dua" element={<AdaptacaoDua onNotificar={adicionarToast} />} />

        {/* US 05: dashboard de métricas, alertas inteligentes e histórico de tratativas */}
        <Route path="/dashboard" element={<DashboardAlertas onNotificar={adicionarToast} />} />

        <Route
          path="/estudo-de-caso"
          element={
            <Navigate
              to={alunoSelecionado ? `/estudantes/${alunoSelecionado.id}/estudo-de-caso` : '/estudantes'}
              replace
            />
          }
        />
        <Route
          path="/pei"
          element={
            <Navigate
              to={alunoSelecionado ? `/estudantes/${alunoSelecionado.id}/pei` : '/estudantes'}
              replace
            />
          }
        />
        <Route
          path="/pea"
          element={
            <Navigate
              to={alunoSelecionado ? `/estudantes/${alunoSelecionado.id}/pea` : '/estudantes'}
              replace
            />
          }
        />
        <Route
          path="/plano-de-acao"
          element={
            <Navigate
              to={
                alunoSelecionado
                  ? `/estudantes/${alunoSelecionado.id}/plano-de-acao`
                  : '/estudantes'
              }
              replace
            />
          }
        />

            <Route
              path="/estudantes/:id/prontuario"
              element={
                erroAlunoRota ? (
                  <CardErroEstudante
                    mensagem={erroAlunoRota}
                    onVoltar={() => navigate('/estudantes')}
                  />
                ) : !alunoSelecionado ? (
                  <CardCarregamento mensagem="Carregando dados do estudante..." />
                ) : (
                  <>
                    <div className="mb-4">
                      <button
                        type="button"
                        onClick={() => navigate('/estudantes')}
                        className="inline-flex items-center gap-2 text-xs font-semibold text-ifpb-teal hover:text-ifpb-tealHover cursor-pointer transition-colors px-3 py-1.5 rounded-lg bg-emerald-50 hover:bg-emerald-100/70 border border-emerald-200 shadow-2xs"
                      >
                        <ArrowLeft className="w-4 h-4" />
                        Voltar para Gestão de Estudantes
                      </button>
                    </div>

                    {header && <StudentHeader header={header} />}
                    {!header && (loadingHeader || errorHeader) && (
                      <div className="bg-white rounded-lg shadow-sm border border-gray-200 p-6 mb-6">
                        {loadingHeader && (
                          <div className="flex items-center">
                            <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-ifpb-teal"></div>
                            <span className="ml-3 text-sm text-gray-600">Carregando cabeçalho...</span>
                          </div>
                        )}
                        {errorHeader && !loadingHeader && (
                          <p className="text-sm text-red-700">Erro ao carregar cabeçalho: {errorHeader}</p>
                        )}
                      </div>
                    )}

                    {/* Barra de Atalhos Rápidos do Prontuário (Task #13 / US 09) */}
                    <ProntuarioQuickActions
                      alunoNome={alunoEmFoco.nome}
                      estudoStatus={estudoAtual?.status ?? null}
                      carregandoEstudo={carregandoEstudo}
                      onNovoAtendimento={() => setModalAtivo('ATENDIMENTO')}
                      onNovoEstudo={() => {
                        if (estudoAtual?.status === 'ENCERRADO' || estudoAtual?.status === 'ATIVO') {
                          adicionarToast(
                            'alerta',
                            'Estudo de Caso Já Concluído',
                            'Este estudante já possui um Estudo de Caso concluído. Exibindo o registro em modo visualização.'
                          );
                          navigate(`/estudantes/${alunoSelecionado.id}/estudo-de-caso`);
                          return;
                        }
                        setModalAtivo('ESTUDO');
                      }}
                      onEmitirRae={() => setModalAtivo('EMITIR_RAE')}
                      onGerarDossie={() => setModalAtivo('GERAR_DOSSIE')}
                      onNovaAta={() => {
                        setAtaEmEdicao(null);
                        setModalAtivo('NOVA_ATA');
                      }}
                      podeGerirAtas={podeGerirAtas}
                    />

                    <SecaoAtasReuniao
                      atas={atasDoAluno}
                      loading={loadingAtas}
                      error={errorAtas}
                      podeGerir={podeGerirAtas}
                      onNovaAta={() => {
                        setAtaEmEdicao(null);
                        setModalAtivo('NOVA_ATA');
                      }}
                      onAbrirAta={(ata) => {
                        if (ata.status === 'RASCUNHO' && podeGerirAtas) {
                          setAtaEmEdicao(ata);
                          setModalAtivo('NOVA_ATA');
                          return;
                        }
                        setAtaAberta({ id: ata.id, modo: 'DETALHE' });
                      }}
                      onEmitirTermo={(ata) => setAtaAberta({ id: ata.id, modo: 'TERMO' })}
                    />

                    <div className="mb-6">
                      <Timeline
                        events={timeline}
                        loading={loadingTimeline}
                        error={errorTimeline}
                        atendimentos={atendimentosPorId}
                        atas={atasPorId}
                        onVisualizarAta={(ataId) => setAtaAberta({ id: ataId, modo: 'DETALHE' })}
                        onEditarAta={(ata) => {
                          setAtaEmEdicao(ata);
                          setModalAtivo('NOVA_ATA');
                        }}
                        onEmitirTermoAta={(ata) => setAtaAberta({ id: ata.id, modo: 'TERMO' })}
                        onAtendimentoAtualizado={(atualizado) => {
                          setAtendimentosPorId((prev) => ({ ...prev, [atualizado.id]: atualizado }));
                          adicionarToast(
                            'sucesso',
                            'Atendimento Atualizado',
                            `As alterações do atendimento de ${alunoEmFoco.nome} foram salvas.`
                          );
                        }}
                      />
                    </div>

                    <TelaAluno
                      alunoSelecionado={alunoSelecionado}
                      estudoAtual={estudoAtual}
                      indicadores={indicadores}
                      onAbrirFormularioEstudo={() => navigate(`/estudantes/${alunoSelecionado.id}/estudo-de-caso`)}
                      onCriarPlanoAcao={handleCriarPlanoAcao}
                      quantidadePlanosAcao={planosAcaoDoAluno.length}
                      peiAtual={peiAtual}
                      onAbrirFormularioPei={() => navigate(`/estudantes/${alunoSelecionado.id}/pei`)}
                      onAbrirFormularioPea={() => navigate(`/estudantes/${alunoSelecionado.id}/pea`)}
                      onAbrirFormularioRai={() => navigate(`/estudantes/${alunoSelecionado.id}/rai`)}
                    />

                    {/* US 09 / TA11.2 e TA11.3: históricos sensíveis e anexos com RBAC visual */}
                    <div className="mt-6">
                      <SecaoProntuarioRbac
                        key={`${alunoSelecionado.id}-${revisaoProntuario}`}
                        alunoId={alunoSelecionado.id}
                      />
                    </div>
                  </>
                )
              }
            />
            <Route
              path="/estudantes/:id/pei"
              element={
                erroAlunoRota ? (
                  <CardErroEstudante
                    mensagem={erroAlunoRota}
                    onVoltar={() => navigate('/estudantes')}
                  />
                ) : !alunoSelecionado || loadingPei ? (
                  <CardCarregamento mensagem="Carregando Plano Educacional Individualizado (PEI)..." />
                ) : (
                  <FormularioPei
                    aluno={alunoSelecionado}
                    peiExistente={peiAtual}
                    dificuldades={dificuldadesDoEstudo}
                    peasVinculados={peasDoAluno}
                    onAbrirPea={(pea) => {
                      setPeaAtual(pea ?? null);
                      navigate(`/estudantes/${alunoSelecionado.id}/pea`);
                    }}
                    onPermissoesAnexosAtualizadas={(atualizado) => {
                      setPeiAtual(atualizado);
                      adicionarToast(
                        'sucesso',
                        'Permissões Atualizadas',
                        'As permissões de visualização dos anexos do PEI foram atualizadas.'
                      );
                    }}
                    onSalvar={handleSalvarPei}
                    onVoltar={() => irParaProntuario(alunoSelecionado.id)}
                    isLoading={isLoading}
                  />
                )
              }
            />
            <Route
              path="/estudantes/:id/pea"
              element={
                erroAlunoRota ? (
                  <CardErroEstudante
                    mensagem={erroAlunoRota}
                    onVoltar={() => navigate('/estudantes')}
                  />
                ) : !alunoSelecionado || loadingPea ? (
                  <CardCarregamento mensagem="Carregando Plano de Ensino Adaptado (PEA)..." />
                ) : (
                  <FormularioPea
                    aluno={alunoSelecionado}
                    peaExistente={peaAtual}
                    peasExistentes={peasDoAluno}
                    onSelecionarPea={(pea) => setPeaAtual(pea)}
                    onNovoPea={() => setPeaAtual(null)}
                    peiId={peiAtual?.id}
                    peiSemestreAno={peiAtual?.semestreAno}
                    onSalvar={handleSalvarPea}
                    onVoltar={() => irParaProntuario(alunoSelecionado.id)}
                    isLoading={isLoading}
                  />
                )
              }
            />
            <Route
              path="/estudantes/:id/plano-de-acao"
              element={
                erroAlunoRota ? (
                  <CardErroEstudante
                    mensagem={erroAlunoRota}
                    onVoltar={() => navigate('/estudantes')}
                  />
                ) : !alunoSelecionado || loadingPlanoAcao || carregandoEstudo ? (
                  <CardCarregamento mensagem="Carregando Plano de Ação..." />
                ) : !estudoConcluidoParaPlanoAcao && planosAcaoDoAluno.length === 0 ? (
                  <CardErroEstudante
                    mensagem="O Plano de Ação só pode ser elaborado após a conclusão do Estudo de Caso."
                    onVoltar={() => irParaProntuario(alunoSelecionado.id)}
                  />
                ) : (
                  <FormularioPlanoAcao
                    key={planoAcaoEmFoco?.id ?? 'novo'}
                    aluno={alunoSelecionado}
                    planoExistente={planoAcaoEmFoco}
                    planosExistentes={planosAcaoDoAluno}
                    onSelecionarPlano={(planoId) => setPlanoAcaoEmFocoId(planoId)}
                    onNovoPlano={() => setPlanoAcaoEmFocoId('__novo__')}
                    onSalvar={handleSalvarPlanoAcao}
                    onExcluir={handleExcluirPlanoAcao}
                    onVoltar={() => irParaProntuario(alunoSelecionado.id)}
                    isLoading={isLoading}
                  />
                )
              }
            />
            <Route
              path="/estudantes/:id/rai"
              element={
                erroAlunoRota ? (
                  <CardErroEstudante
                    mensagem={erroAlunoRota}
                    onVoltar={() => navigate('/estudantes')}
                  />
                ) : !alunoSelecionado || loadingRai ? (
                  <CardCarregamento mensagem="Carregando Relatório de Acompanhamento Individualizado (Anexo V)..." />
                ) : (
                  <FormularioRai
                    key={raiEmFoco?.id ?? 'novo-rai'}
                    aluno={alunoSelecionado}
                    raiExistente={raiEmFoco}
                    raisExistentes={raisDoAluno}
                    peiId={peiAtual?.id}
                    acompanhamentoId={
                      peiAtual?.acompanhamentoId ||
                      peasDoAluno[0]?.acompanhamentoId ||
                      planosAcaoDoAluno[0]?.acompanhamentoId ||
                      null
                    }
                    onSelecionarRai={(id) => setRaiEmFocoId(id)}
                    onNovoRai={() => setRaiEmFocoId('__novo__')}
                    onSalvar={handleSalvarRai}
                    onExcluir={handleExcluirRai}
                    onVoltar={() => irParaProntuario(alunoSelecionado.id)}
                    isLoading={isLoading}
                  />
                )
              }
            />
            <Route
              path="/estudantes/:id/estudo-de-caso"
              element={
                erroAlunoRota ? (
                  <CardErroEstudante
                    mensagem={erroAlunoRota}
                    onVoltar={() => navigate('/estudantes')}
                  />
                ) : !alunoSelecionado || carregandoEstudo ? (
                  <CardCarregamento mensagem="Carregando Estudo de Caso..." />
                ) : (
                  <FormularioEstudoDeCaso
                    aluno={alunoSelecionado}
                    estudoExistente={estudoEmFoco}
                    versoes={estudosDoAluno}
                    novaAvaliacaoEmAndamento={iniciandoNovaVersao}
                    indicadoresDisponiveis={indicadores}
                    onSalvarRascunho={handleSalvarRascunho}
                    onConcluir={handleConcluir}
                    onExcluirRascunho={estudoEmFoco?.status === 'RASCUNHO' ? handleExcluirRascunho : undefined}
                    onReabrir={podeReabrirEstudoEmFoco ? handleReabrirEstudo : undefined}
                    onSelecionarVersao={handleSelecionarVersao}
                    onNovaAvaliacao={podeIniciarNovaAvaliacao ? handleIniciarNovaAvaliacao : undefined}
                    onCancelarNovaAvaliacao={handleCancelarNovaAvaliacao}
                    onVoltar={() => irParaProntuario(alunoSelecionado.id)}
                    isLoading={isLoading}
                  />
                )
              }
            />
            <Route path="*" element={<RedirecionarParaInicioDoCargo />} />
          </Route>
        </Routes>
  );

  return (
    <>
      {/* Alertas Toasts flutuantes */}
      <ToastAlert toasts={toasts} onFechar={removerToast} />

      {/* Modal global de sigilo clínico/LGPD (403) */}
      <ModalAcessoNegadoLGPD />

      {isLogin ? (
        <div className="h-screen overflow-hidden bg-[#F8FAF8] flex flex-col justify-between selection:bg-ifpb-teal selection:text-white">
          <main className="w-full flex-1 flex items-center justify-center p-4 overflow-y-auto">
            {rotasAplicacao}
          </main>

          <footer className="w-full bg-[#1A2E26] text-gray-300 text-xs border-t border-gray-800 py-3 sm:py-4 mt-0">
            <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 flex flex-col sm:flex-row items-center justify-between gap-4">
              <div className="flex items-center space-x-3">
                <div className="w-2.5 h-2.5 rounded-full bg-ifpb-green"></div>
                <p className="font-medium text-white">
                  Instituto Federal de Educação, Ciência e Tecnologia da Paraíba &bull; Campus Cajazeiras
                </p>
              </div>
              <p className="text-gray-400">
                CLAI - Coordenação Local de Acessibilidade e Inclusão &bull; Sistema SIGI
              </p>
            </div>
          </footer>
        </div>
      ) : (
        <LayoutAutenticado
          subTitle={subTitle}
          searchTerm={termoBusca}
          onSearch={setTermoBusca}
        >
          {rotasAplicacao}
        </LayoutAutenticado>
      )}

      {/* Modais de Ações Rápidas do Prontuário com Aluno Pré-carregado (Ref. TA9.3) */}
      <ModalNovoAtendimento
        isOpen={modalAtivo === 'ATENDIMENTO'}
        onClose={() => setModalAtivo(null)}
        aluno={alunoEmFoco}
        onSuccess={async (atendimento) => {
          // TA4.1/TA4.2: já persistido no PostgreSQL; recarrega a Linha do Tempo para exibi-lo de imediato.
          setAtendimentosPorId((prev) => ({ ...prev, [atendimento.id]: atendimento }));
          if (alunoSelecionado) {
            await carregarTimeline(alunoSelecionado.id);
          }
          adicionarToast(
            'sucesso',
            'Atendimento Registrado',
            `Novo atendimento de ${alunoEmFoco.nome} (${alunoEmFoco.matricula}) salvo e adicionado à Linha do Tempo.`
          );
        }}
        onError={(titulo, detalhe) => adicionarToast('erro', titulo, detalhe)}
      />

      <ModalNovoEstudo
        key={`modal-estudo-${estudoAtual?.id || 'novo'}-${estudoAtual?.status || 'pendente'}`}
        isOpen={modalAtivo === 'ESTUDO'}
        onClose={() => setModalAtivo(null)}
        aluno={alunoEmFoco}
        indicadoresDisponiveis={indicadores}
        estudoExistente={estudoAtual}
        onSuccess={async (estudo, modo) => {
          if (alunoSelecionado) {
            await sincronizarEstudos(alunoSelecionado.id, estudo);
            await carregarTimeline(alunoSelecionado.id);
          } else {
            setEstudoAtual(estudo);
          }
          adicionarToast(
            'sucesso',
            modo === 'RASCUNHO' ? 'Rascunho de Estudo Salvo' : 'Estudo de Caso Concluído!',
            modo === 'RASCUNHO'
              ? `O rascunho de ${alunoEmFoco.nome} foi salvo e registrado na Linha do Tempo.`
              : `Estudo de Caso de ${alunoEmFoco.nome} finalizado e Linha do Tempo atualizada.`
          );
        }}
        onError={(titulo, detalhe) => adicionarToast('erro', titulo, detalhe)}
      />

      <ModalAta
        key={`modal-ata-${ataEmEdicao?.id ?? 'nova'}`}
        isOpen={modalAtivo === 'NOVA_ATA'}
        onClose={() => {
          setModalAtivo(null);
          setAtaEmEdicao(null);
        }}
        aluno={alunoEmFoco}
        ataExistente={ataEmEdicao}
        onSuccess={async (ata: AtaReuniaoResponseDTO, acao: AcaoAta) => {
          setAtasPorId((prev) => ({ ...prev, [ata.id]: ata }));
          setAtasDoAluno((prev) =>
            prev.some((item) => item.id === ata.id)
              ? prev.map((item) => (item.id === ata.id ? ata : item))
              : [ata, ...prev],
          );
          if (alunoSelecionado) {
            // TA8.1/TA8.2: a ata passa a constar no prontuário e na Linha do Tempo na hora.
            await carregarTimeline(alunoSelecionado.id);
            await carregarAtas(alunoSelecionado.id);
          }
          const avisos: Record<AcaoAta, { titulo: string; mensagem: string }> = {
            CRIADO: {
              titulo: 'Rascunho de Ata Salvo',
              mensagem: `O rascunho da reunião com ${alunoEmFoco.nome} foi registrado no prontuário.`,
            },
            ATUALIZADO: {
              titulo: 'Ata Atualizada',
              mensagem: 'As alterações do rascunho foram salvas.',
            },
            DOCUMENTO: {
              titulo: 'Documento Assinado Anexado',
              mensagem: 'O documento foi cifrado e vinculado à ata.',
            },
            ASSINATURAS: {
              titulo: 'Assinaturas Registradas',
              mensagem: 'As assinaturas digitais dos participantes foram auditadas.',
            },
            FINALIZADO: {
              titulo: 'Ata Finalizada',
              mensagem: `A ata de ${alunoEmFoco.nome} foi finalizada e já aparece na Linha do Tempo.`,
            },
          };
          const aviso = avisos[acao];
          adicionarToast('sucesso', aviso.titulo, aviso.mensagem);
        }}
      />

      {ataAberta && (
        <ModalDetalheAta
          key={`modal-detalhe-ata-${ataAberta.id}-${ataAberta.modo}`}
          ataId={ataAberta.id}
          ataInicial={atasPorId[ataAberta.id] ?? null}
          modoInicial={ataAberta.modo}
          podeGerir={podeGerirAtas}
          onClose={() => setAtaAberta(null)}
          onAtualizada={(atualizada) => {
            setAtasPorId((prev) => ({ ...prev, [atualizada.id]: atualizada }));
            setAtasDoAluno((prev) =>
              prev.map((item) => (item.id === atualizada.id ? atualizada : item)),
            );
            if (alunoSelecionado) void carregarTimeline(alunoSelecionado.id);
          }}
          onTermoAdicionado={() =>
            adicionarToast('sucesso', 'Termo Aditivo Emitido', 'O ajuste foi anexado à ata sem alterar os campos originais.')
          }
          onEditarRascunho={(ata) => {
            setAtaEmEdicao(ata);
            setModalAtivo('NOVA_ATA');
          }}
        />
      )}

      <ModalConfirmacaoAcao
        isOpen={modalAtivo === 'EMITIR_RAE' || modalAtivo === 'GERAR_DOSSIE'}
        onClose={() => setModalAtivo(null)}
        aluno={alunoEmFoco}
        tipoDocumento={modalAtivo === 'EMITIR_RAE' ? 'RAE' : 'DOSSIE'}
        peiId={peiAtual?.id}
        acompanhamentoId={peiAtual?.acompanhamentoId}
        onSuccess={async (doc) => {
          // RAE real (POST /api/rais): atualiza a timeline e a central de notificações.
          if ('tipoRelatorio' in doc) {
            notificarAlteracaoNotificacoes();
            await carregarTimeline(doc.alunoId || alunoEmFoco.id);
            adicionarToast(
              'sucesso',
              `${doc.tipoRelatorio} Emitido com Sucesso`,
              `Registro do ${doc.bimestre}º bimestre salvo e incluído na Linha do Tempo de ${alunoEmFoco.nome}.` +
                (doc.indicativoRegressao
                  ? ' Indicativo de regressão enviado ao Coordenador para revisão do PEI.'
                  : '')
            );
            return;
          }

          // Dossiê real (GET .../dossie/exportar): download concluído pelo DossieService.
          if ('protocolo' in doc) {
            const escopo = doc.escopo === 'EXTERNO' ? 'transferência externa' : 'uso interno';
            adicionarToast(
              'sucesso',
              'Dossiê Exportado com Sucesso',
              `Protocolo ${doc.protocolo} • Escopo ${escopo}. Arquivo baixado com ${
                doc.atasReuniao?.length ?? 0
              } ata(s), ${doc.convocacoes?.length ?? 0} convocação(ões) e ${
                doc.logsAuditoria?.length ?? 0
              } registro(s) de auditoria.`
            );
            return;
          }

          adicionarToast('sucesso', 'Documento Gerado com Sucesso', 'Exportação concluída.');
        }}
        onError={(titulo, detalhe) => adicionarToast('erro', titulo, detalhe)}
      />
    </>
  );
};

export const App: React.FC = () => {
  const { autenticado, sessao } = useAuth();
  return <AppConteudo key={autenticado ? (sessao?.userId || 'auth') : 'anon'} />;
};

export default App;
