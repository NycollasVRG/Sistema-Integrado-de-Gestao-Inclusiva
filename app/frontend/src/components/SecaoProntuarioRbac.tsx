import React, { useEffect, useRef, useState } from 'react';
import { CheckCircle2, Download, FileLock2, FileText, HeartHandshake, Lock, Upload, Users } from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { AnexoService, buscarProntuarioConsolidado } from '../services/anexoService';
import { notificarAcessoNegado } from '../services/authSessao';
import { isProblem } from '../services/apiClient';
import { isAnexoSensivel, ROTULO_CLASSIFICACAO, type AnexoEstudanteDTO } from '../types/anexo';
import type { ProntuarioConsolidadoDTO } from '../types/prontuario';
import { ModalUploadAnexo } from './ModalUploadAnexo';

interface Props {
  alunoId: string;
}

function formatarTamanho(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

/**
 * Seção RBAC do Prontuário Unificado (US 09):
 * - TA11.3: históricos familiar/socioemocional só aparecem para Restrição Moderada ou superior
 *   E quando o back-end os enviou (chaves omitidas para ACESSO_FUNCIONAL).
 * - TA11.2: laudos sensíveis exibem cadeado e só baixam com SUPER_RESTRICAO + autorizacaoSaude.
 * Use `key={alunoId}` no pai para reiniciar o estado ao trocar de aluno.
 */
export const SecaoProntuarioRbac: React.FC<Props> = ({ alunoId }) => {
  const { podeAcessarDadosSensiveis, podeBaixarLaudo, isCoordenador } = useAuth();
  const [prontuario, setProntuario] = useState<ProntuarioConsolidadoDTO | null>(null);
  const [anexos, setAnexos] = useState<AnexoEstudanteDTO[]>([]);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState<string | null>(null);
  const [erroAnexos, setErroAnexos] = useState<string | null>(null);
  const [baixandoId, setBaixandoId] = useState<string | null>(null);
  const [erroDownload, setErroDownload] = useState<string | null>(null);
  const [modalUploadAberto, setModalUploadAberto] = useState(false);
  const [mensagemSucessoUpload, setMensagemSucessoUpload] = useState<string | null>(null);
  const sincronizacaoRef = useRef<AbortController | null>(null);

  useEffect(() => {
    const controlador = new AbortController();
    Promise.allSettled([
      buscarProntuarioConsolidado(alunoId, controlador.signal),
      AnexoService.listarPorAluno(alunoId, controlador.signal),
    ]).then(([resPront, resAnexos]) => {
      if (controlador.signal.aborted) return;
      if (resPront.status === 'fulfilled') {
        setProntuario(resPront.value);
      }
      if (resAnexos.status === 'fulfilled') {
        setAnexos(resAnexos.value);
        setErroAnexos(null);
      } else {
        const motivo = resAnexos.reason as unknown;
        setErroAnexos(
          isProblem(motivo)
            ? motivo.detail || motivo.title || 'Não foi possível carregar os anexos.'
            : 'Não foi possível carregar os anexos deste estudante.',
        );
      }
      if (resPront.status === 'rejected' && resAnexos.status === 'rejected') {
        const motivo = resPront.reason as unknown;
        setErro(isProblem(motivo) ? motivo.detail : 'Não foi possível carregar o prontuário.');
      }
      setCarregando(false);
    });
    return () => {
      controlador.abort();
      sincronizacaoRef.current?.abort();
    };
  }, [alunoId]);

  const handleUploadSucesso = (novoAnexo: AnexoEstudanteDTO) => {
    setAnexos((prev) => [novoAnexo, ...prev.filter((item) => item.id !== novoAnexo.id)]);
    setErro(null);
    setErroAnexos(null);
    setErroDownload(null);
    const notaSigiloLaudo =
      novoAnexo.classificacao === 'LAUDO_MEDICO' && !isCoordenador
        ? ' Laudos Médicos ficam restritos à Coordenação da CLAI até liberação do seu cargo no Estudo de Caso.'
        : '';
    setMensagemSucessoUpload(
      `"${novoAnexo.nomeOriginal}" (${ROTULO_CLASSIFICACAO[novoAnexo.classificacao] ?? novoAnexo.classificacao}) enviado com sucesso.${notaSigiloLaudo}`,
    );
    // Sincroniza listagem com o backend para manter ordenação, RBAC e metadados atualizados.
    sincronizacaoRef.current?.abort();
    const controlador = new AbortController();
    sincronizacaoRef.current = controlador;
    void AnexoService.listarPorAluno(alunoId, controlador.signal)
      .then((lista) => {
        if (!controlador.signal.aborted) setAnexos(lista);
      })
      .catch(() => {
        // Mantém a inserção otimista já exibida na tela.
      });
  };

  const anexoBloqueadoParaPerfil = (anexo: AnexoEstudanteDTO): boolean => {
    // LAUDO_MEDICO já é filtrado pelo backend (só chegam laudos permitidos ao COORDENADOR ou cargos liberados).
    if (anexo.classificacao === 'LAUDO_MEDICO') {
      return false;
    }
    if (anexo.classificacao === 'DIAGNOSTICO_NEUROPSICOLOGICO') {
      return !podeBaixarLaudo;
    }
    return false;
  };

  const baixar = async (anexo: AnexoEstudanteDTO) => {
    setErroDownload(null);
    // TA11.2: bloqueio preventivo para diagnósticos neuropsicológicos sem SUPER_RESTRICAO + autorizacaoSaude.
    if (anexoBloqueadoParaPerfil(anexo)) {
      notificarAcessoNegado();
      return;
    }
    setBaixandoId(anexo.id);
    try {
      await AnexoService.baixar(anexo);
    } catch {
      setErroDownload(`Falha ao baixar "${anexo.nomeOriginal}". Verifique sua conexão e permissões.`);
    } finally {
      setBaixandoId(null);
    }
  };

  // TA11.3: ocultação total (nenhum placeholder) quando sem permissão ou sem dados.
  const mostrarFamiliar = podeAcessarDadosSensiveis && !!prontuario?.historicoFamiliar;
  const mostrarSocioemocional = podeAcessarDadosSensiveis && !!prontuario?.historicoSocioemocional;

  return (
    <div className="space-y-6">
      {(mostrarFamiliar || mostrarSocioemocional) && (
        <div className="bg-white border border-gray-200 rounded-xl shadow-sm p-6 space-y-4">
          <h3 className="text-sm font-bold text-ifpb-dark flex items-center">
            <Lock className="w-4 h-4 mr-2 text-ifpb-teal" />
            Históricos Sensíveis (acesso restrito)
          </h3>
          {mostrarFamiliar && (
            <div>
              <span className="text-xs font-semibold text-gray-500 uppercase flex items-center">
                <Users className="w-3.5 h-3.5 mr-1" /> Histórico Familiar
              </span>
              <p className="text-sm text-gray-800 bg-gray-50 border border-gray-200 rounded-lg p-3 mt-1 whitespace-pre-line">
                {prontuario?.historicoFamiliar}
              </p>
            </div>
          )}
          {mostrarSocioemocional && (
            <div>
              <span className="text-xs font-semibold text-gray-500 uppercase flex items-center">
                <HeartHandshake className="w-3.5 h-3.5 mr-1" /> Histórico Socioemocional
              </span>
              <p className="text-sm text-gray-800 bg-gray-50 border border-gray-200 rounded-lg p-3 mt-1 whitespace-pre-line">
                {prontuario?.historicoSocioemocional}
              </p>
            </div>
          )}
        </div>
      )}

      <div className="bg-white border border-gray-200 rounded-xl shadow-sm p-6 space-y-3">
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
          <h3 className="text-sm font-bold text-ifpb-dark flex items-center">
            <FileText className="w-4 h-4 mr-2 text-ifpb-teal" />
            Anexos e Documentos
          </h3>
          <button
            type="button"
            onClick={() => {
              setMensagemSucessoUpload(null);
              setModalUploadAberto(true);
            }}
            className="inline-flex items-center justify-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-bold text-white bg-ifpb-teal hover:bg-ifpb-tealHover shadow-2xs transition-colors cursor-pointer self-start sm:self-auto"
          >
            <Upload className="w-3.5 h-3.5" />
            Enviar Anexo
          </button>
        </div>

        {mensagemSucessoUpload && (
          <p
            role="status"
            className="text-xs text-emerald-800 bg-emerald-50 p-2.5 rounded-lg border border-emerald-200 flex items-center gap-2"
          >
            <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" />
            <span>{mensagemSucessoUpload}</span>
          </p>
        )}

        {erroDownload && (
          <p role="alert" className="text-xs text-red-700 bg-red-50 p-2.5 rounded-lg border border-red-200">
            {erroDownload}
          </p>
        )}

        {carregando && (
          <div className="flex items-center gap-2.5 py-4 text-xs text-gray-500">
            <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-ifpb-teal" />
            <span>Carregando anexos e laudos...</span>
          </div>
        )}
        {(erro || erroAnexos) && !carregando && (
          <p role="alert" className="text-xs text-red-700 bg-red-50 p-2.5 rounded-lg border border-red-200">
            {erroAnexos || erro}
          </p>
        )}
        {!carregando && !erro && !erroAnexos && anexos.length === 0 && (
          <div className="p-6 text-center text-gray-400 border border-dashed border-gray-200 rounded-lg text-xs space-y-1">
            <FileText className="w-7 h-7 mx-auto text-gray-300" />
            <p className="font-medium text-gray-600">Nenhum anexo cadastrado</p>
            <p className="text-gray-400">Não há laudos médicos ou documentos vinculados a este estudante.</p>
          </div>
        )}

        <ul className="divide-y divide-gray-100">
          {anexos.map((anexo) => {
            const sensivel = isAnexoSensivel(anexo.classificacao);
            const bloqueado = anexoBloqueadoParaPerfil(anexo);
            return (
              <li key={anexo.id} className="py-3 flex items-center justify-between gap-3">
                <div className="flex items-center gap-3 min-w-0">
                  {bloqueado ? (
                    <FileLock2
                      className="w-5 h-5 text-red-600 shrink-0"
                      aria-label="Documento protegido por sigilo clínico"
                    />
                  ) : (
                    <FileText className="w-5 h-5 text-ifpb-teal shrink-0" />
                  )}
                  <div className="min-w-0">
                    <p className="text-sm font-semibold text-gray-800 truncate">{anexo.nomeOriginal}</p>
                    <p className="text-xs text-gray-500">
                      {ROTULO_CLASSIFICACAO[anexo.classificacao] ?? anexo.classificacao} &bull;{' '}
                      {formatarTamanho(anexo.tamanhoBytes)} &bull;{' '}
                      {new Date(anexo.criadoEm).toLocaleDateString('pt-BR')}
                    </p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => baixar(anexo)}
                  disabled={baixandoId === anexo.id}
                  className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-bold border shrink-0 cursor-pointer disabled:opacity-50 ${
                    bloqueado
                      ? 'text-red-700 bg-red-50 border-red-200 hover:bg-red-100'
                      : 'text-ifpb-teal border-ifpb-teal hover:bg-ifpb-tealLight'
                  }`}
                >
                  {bloqueado ? <Lock className="w-3.5 h-3.5" /> : <Download className="w-3.5 h-3.5" />}
                  {sensivel ? 'Visualizar/Baixar Laudo' : 'Baixar'}
                </button>
              </li>
            );
          })}
        </ul>
      </div>

      <ModalUploadAnexo
        isOpen={modalUploadAberto}
        onClose={() => setModalUploadAberto(false)}
        alunoId={alunoId}
        onUploadSucesso={handleUploadSucesso}
      />
    </div>
  );
};
