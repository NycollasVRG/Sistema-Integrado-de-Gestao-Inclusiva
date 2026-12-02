import React, { useState } from 'react';
import {
  AlertTriangle,
  Check,
  CheckCircle,
  FilePlus2,
  RotateCw,
  Save,
  Tag,
  Trash2,
} from 'lucide-react';
import { ModalBase } from './ModalBase';
import { ModalAlunoHeader } from './ModalAlunoHeader';
import { ConfirmModal } from './ConfirmModal';
import { ProntuarioService } from '../services/prontuarioService';
import { EstudoDeCasoService } from '../services/estudoDeCasoService';
import { isProblem } from '../services/apiClient';
import type {
  EstudoDeCasoResponseDTO,
  IndicadorReutilizavel,
} from '../types/estudoDeCaso';
import type { AlunoModalData } from '../types/prontuarioAcoes';

export interface ModalNovoEstudoProps {
  isOpen: boolean;
  onClose: () => void;
  aluno: AlunoModalData;
  indicadoresDisponiveis: IndicadorReutilizavel[];
  estudoExistente?: EstudoDeCasoResponseDTO | null;
  onSuccess: (
    estudo: EstudoDeCasoResponseDTO,
    modo: 'RASCUNHO' | 'ENCERRADO'
  ) => void | Promise<void>;
  onExcluirRascunho?: (estudoId: string) => Promise<void>;
  onError?: (titulo: string, detalhe: string) => void;
}

export const ModalNovoEstudo: React.FC<ModalNovoEstudoProps> = (props) => {
  if (!props.isOpen) return null;
  const chave = `${props.aluno.id}-${props.estudoExistente?.id ?? 'novo'}-${props.estudoExistente?.status ?? 'pendente'}`;
  return <ModalNovoEstudoConteudo key={chave} {...props} />;
};

const ModalNovoEstudoConteudo: React.FC<ModalNovoEstudoProps> = ({
  isOpen,
  onClose,
  aluno,
  indicadoresDisponiveis,
  estudoExistente,
  onSuccess,
  onExcluirRascunho,
  onError,
}) => {
  const isRascunhoExistente = estudoExistente?.status === 'RASCUNHO';
  const isConcluidoExistente =
    estudoExistente?.status === 'ENCERRADO' || estudoExistente?.status === 'ATIVO';

  const diagnosticoInicial = isRascunhoExistente ? estudoExistente?.diagnosticoInicial || '' : '';
  const historicoInicial = isRascunhoExistente ? estudoExistente?.historico || '' : '';
  const indicadoresIniciais = isRascunhoExistente ? estudoExistente?.indicadoresIds || [] : [];

  const [diagnostico, setDiagnostico] = useState<string>(diagnosticoInicial);
  const [historico, setHistorico] = useState<string>(historicoInicial);
  const [indicadoresSelecionados, setIndicadoresSelecionados] = useState<string[]>(indicadoresIniciais);

  const [erroDiagnostico, setErroDiagnostico] = useState<string | null>(null);
  const [erroHistorico, setErroHistorico] = useState<string | null>(null);
  const [erroIndicadores, setErroIndicadores] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState<boolean>(false);
  const [modoEnvio, setModoEnvio] = useState<'RASCUNHO' | 'ENCERRADO' | null>(null);
  const [confirmarDescarteRascunho, setConfirmarDescarteRascunho] = useState<boolean>(false);
  const [confirmarFecharComAlteracoes, setConfirmarFecharComAlteracoes] = useState<boolean>(false);

  const indicadoresMudaram =
    indicadoresSelecionados.length !== indicadoresIniciais.length ||
    indicadoresSelecionados.some((id) => !indicadoresIniciais.includes(id));

  const isDirty =
    !isConcluidoExistente &&
    (diagnostico !== diagnosticoInicial ||
      historico !== historicoInicial ||
      indicadoresMudaram);

  const fecharSemConfirmar = () => {
    setErroDiagnostico(null);
    setErroHistorico(null);
    setErroIndicadores(null);
    setConfirmarFecharComAlteracoes(false);
    onClose();
  };

  const handleFechar = () => {
    if (isSubmitting) return;
    if (isDirty) {
      setConfirmarFecharComAlteracoes(true);
      return;
    }
    fecharSemConfirmar();
  };

  const handleConfirmarDescarteRascunho = async () => {
    if (!estudoExistente || !onExcluirRascunho) return;
    setIsSubmitting(true);
    try {
      await onExcluirRascunho(estudoExistente.id);
      setConfirmarDescarteRascunho(false);
      fecharSemConfirmar();
    } finally {
      setIsSubmitting(false);
    }
  };

  const toggleIndicador = (id: string) => {
    setIndicadoresSelecionados((prev) => {
      const novos = prev.includes(id)
        ? prev.filter((item) => item !== id)
        : [...prev, id];
      if (novos.length > 0) {
        setErroIndicadores(null);
      }
      return novos;
    });
  };

  const enviarEstudo = async (modo: 'RASCUNHO' | 'ENCERRADO') => {
    if (isConcluidoExistente) {
      onError?.(
        'Estudo de Caso Já Concluído',
        'Este estudante já possui um Estudo de Caso concluído e não pode receber um duplicado.'
      );
      return;
    }

    if (modo === 'ENCERRADO') {
      const diagnosticoInvalido = !diagnostico.trim();
      const historicoInvalido = !historico.trim();
      const indicadoresInvalidos = indicadoresSelecionados.length === 0;

      setErroDiagnostico(
        diagnosticoInvalido
          ? 'O Diagnóstico Inicial é obrigatório para concluir o Estudo de Caso.'
          : null
      );
      setErroHistorico(
        historicoInvalido ? 'O Histórico é obrigatório para concluir o Estudo de Caso.' : null
      );
      setErroIndicadores(
        indicadoresInvalidos
          ? 'Selecione pelo menos uma Deficiência/Indicador identificada para o aluno.'
          : null
      );

      if (diagnosticoInvalido || historicoInvalido || indicadoresInvalidos) return;
    } else {
      setErroDiagnostico(null);
      setErroHistorico(null);
      setErroIndicadores(null);
    }

    // Conclusão gera a versão vigente (ATIVO); o rótulo 'ENCERRADO' do modo é apenas de UI.
    const statusEnvio = modo === 'ENCERRADO' ? 'ATIVO' : 'RASCUNHO';

    setModoEnvio(modo);
    setIsSubmitting(true);
    try {
      let resultado: EstudoDeCasoResponseDTO;

      if (isRascunhoExistente && estudoExistente) {
        resultado = await EstudoDeCasoService.atualizar(estudoExistente.id, {
          status: statusEnvio,
          diagnosticoInicial: diagnostico.trim(),
          historico: historico.trim(),
          indicadoresIds: indicadoresSelecionados,
        });
      } else {
        resultado = await ProntuarioService.criarEstudoRapido({
          alunoId: aluno.id,
          status: statusEnvio,
          diagnosticoInicial: diagnostico.trim(),
          historico: historico.trim(),
          indicadoresIds: indicadoresSelecionados,
        });
      }

      await onSuccess(resultado, modo);
      onClose();
    } catch (err: unknown) {
      const prob = isProblem(err) ? err : null;
      if (onError) {
        onError(
          prob?.title || 'Falha ao Salvar Estudo de Caso',
          prob?.detail || (err instanceof Error ? err.message : 'Não foi possível salvar o Estudo de Caso.')
        );
      }
    } finally {
      setIsSubmitting(false);
      setModoEnvio(null);
    }
  };

  return (
    <ModalBase
      isOpen={isOpen}
      onClose={handleFechar}
      titulo={isRascunhoExistente ? 'Continuar Estudo de Caso' : 'Novo Estudo de Caso'}
      subtitulo="Preenchimento rápido com identificação do estudante pré-carregada"
      icone={<FilePlus2 className="w-5 h-5" />}
      isLoading={isSubmitting}
      footer={
        <>
          {isRascunhoExistente && estudoExistente && onExcluirRascunho && (
            <button
              type="button"
              onClick={() => setConfirmarDescarteRascunho(true)}
              disabled={isSubmitting}
              className="inline-flex items-center justify-center space-x-1.5 px-3.5 py-2.5 rounded-lg text-xs font-bold text-red-700 hover:text-red-900 hover:bg-red-50 transition-colors cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed sm:mr-auto"
              title="Excluir este rascunho permanentemente"
            >
              <Trash2 className="w-4 h-4 text-red-600" />
              <span>Descartar Rascunho</span>
            </button>
          )}

          <button
            type="button"
            onClick={handleFechar}
            disabled={isSubmitting}
            className="inline-flex items-center justify-center px-4 py-2.5 rounded-lg text-xs font-bold border border-gray-300 text-gray-700 bg-white hover:bg-gray-50 transition-colors cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed"
          >
            Cancelar
          </button>

          <button
            type="button"
            onClick={() => enviarEstudo('RASCUNHO')}
            disabled={isSubmitting || isConcluidoExistente}
            className="inline-flex items-center justify-center space-x-2 px-4 py-2.5 rounded-lg text-xs font-bold border border-ifpb-teal text-ifpb-teal bg-white hover:bg-ifpb-tealLight transition-colors cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed"
          >
            {isSubmitting && modoEnvio === 'RASCUNHO' ? (
              <RotateCw className="w-4 h-4 animate-spin text-ifpb-teal" />
            ) : (
              <Save className="w-4 h-4" />
            )}
            <span>{isSubmitting && modoEnvio === 'RASCUNHO' ? 'Salvando...' : 'Salvar Rascunho'}</span>
          </button>

          <button
            type="button"
            onClick={() => enviarEstudo('ENCERRADO')}
            disabled={isSubmitting || isConcluidoExistente}
            className="inline-flex items-center justify-center space-x-2 px-5 py-2.5 rounded-lg text-xs font-bold text-white bg-ifpb-teal hover:bg-ifpb-tealHover shadow-sm transition-all duration-150 cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed"
          >
            {isSubmitting && modoEnvio === 'ENCERRADO' ? (
              <RotateCw className="w-4 h-4 animate-spin text-white" />
            ) : (
              <CheckCircle className="w-4 h-4" />
            )}
            <span>{isSubmitting && modoEnvio === 'ENCERRADO' ? 'Processando...' : 'Concluir Estudo'}</span>
          </button>
        </>
      }
    >
      {/* Ref. TA9.3: Cabeçalho do Aluno Pré-carregado sem exigir digitação de matrícula */}
      <ModalAlunoHeader aluno={aluno} />

      {/* Campo 1: Diagnóstico Inicial */}
      <div>
        <label
          htmlFor="modal-estudo-diagnostico"
          className="block text-xs font-bold text-ifpb-dark mb-1"
        >
          1. Diagnóstico Inicial / Relato Multidisciplinar{' '}
          <span className="text-ifpb-red">*</span>
        </label>
        <p className="text-[11px] text-gray-500 mb-2">
          Descreva o histórico escolar, condições clínicas apresentadas e necessidades educacionais específicas identificadas.
        </p>
        <textarea
          id="modal-estudo-diagnostico"
          rows={4}
          value={diagnostico}
          onChange={(e) => {
            setDiagnostico(e.target.value);
            if (e.target.value.trim()) setErroDiagnostico(null);
          }}
          placeholder="Digite o parecer técnico e observações iniciais da equipe..."
          disabled={isSubmitting || isConcluidoExistente}
          className={`w-full p-3 rounded-lg text-xs border bg-white text-gray-800 focus:outline-none focus:ring-2 resize-y disabled:bg-gray-100 disabled:cursor-not-allowed ${
            erroDiagnostico
              ? 'border-ifpb-red focus:ring-red-200'
              : 'border-gray-300 focus:ring-ifpb-teal/30 focus:border-ifpb-teal'
          }`}
        />
        {erroDiagnostico && (
          <p className="mt-1.5 text-xs text-ifpb-red flex items-center">
            <AlertTriangle className="w-3.5 h-3.5 mr-1 shrink-0" />
            {erroDiagnostico}
          </p>
        )}
      </div>

      {/* Campo 2: Histórico (obrigatório na conclusão - TA2.3) */}
      <div>
        <label
          htmlFor="modal-estudo-historico"
          className="block text-xs font-bold text-ifpb-dark mb-1"
        >
          2. Histórico <span className="text-ifpb-red">*</span>
        </label>
        <p className="text-[11px] text-gray-500 mb-2">
          Registre o histórico escolar e de acompanhamento do estudante.
        </p>
        <textarea
          id="modal-estudo-historico"
          rows={3}
          value={historico}
          onChange={(e) => {
            setHistorico(e.target.value);
            if (e.target.value.trim()) setErroHistorico(null);
          }}
          placeholder="Descreva o histórico do estudante..."
          disabled={isSubmitting || isConcluidoExistente}
          className={`w-full p-3 rounded-lg text-xs border bg-white text-gray-800 focus:outline-none focus:ring-2 resize-y disabled:bg-gray-100 disabled:cursor-not-allowed ${
            erroHistorico
              ? 'border-ifpb-red focus:ring-red-200'
              : 'border-gray-300 focus:ring-ifpb-teal/30 focus:border-ifpb-teal'
          }`}
        />
        {erroHistorico && (
          <p className="mt-1.5 text-xs text-ifpb-red flex items-center">
            <AlertTriangle className="w-3.5 h-3.5 mr-1 shrink-0" />
            {erroHistorico}
          </p>
        )}
      </div>

      {/* Campo 3: Indicadores Reutilizáveis */}
      <div>
        <div className="flex items-center justify-between mb-1">
          <label className="text-xs font-bold text-ifpb-dark flex items-center">
            <Tag className="w-3.5 h-3.5 mr-1.5 text-ifpb-teal" />
            3. Deficiências / Indicadores Identificados{' '}
            <span className="text-ifpb-red ml-1">*</span>
          </label>
          <span className="text-[11px] font-semibold text-ifpb-teal bg-ifpb-tealLight px-2 py-0.5 rounded-full">
            {indicadoresSelecionados.length} selecionado(s)
          </span>
        </div>
        <p className="text-[11px] text-gray-500 mb-2.5">
          Selecione ao menos um indicador de deficiência ou condição para conclusão do documento:
        </p>

        <div
          className={`grid grid-cols-1 sm:grid-cols-2 gap-2.5 p-3 rounded-lg border ${
            erroIndicadores ? 'border-ifpb-red bg-red-50/20' : 'border-gray-200 bg-gray-50/50'
          }`}
        >
          {indicadoresDisponiveis.map((ind) => {
            const selecionado = indicadoresSelecionados.includes(ind.id);
            return (
              <button
                key={ind.id}
                type="button"
                onClick={() => toggleIndicador(ind.id)}
                disabled={isSubmitting || isConcluidoExistente}
                className={`flex items-start space-x-2.5 p-2.5 rounded-lg border text-left transition-all cursor-pointer disabled:opacity-60 disabled:cursor-not-allowed ${
                  selecionado
                    ? 'bg-ifpb-tealLight border-ifpb-teal text-ifpb-dark shadow-xs'
                    : 'bg-white border-gray-200 text-gray-700 hover:border-ifpb-teal/40'
                }`}
              >
                <div
                  className={`w-4 h-4 rounded mt-0.5 flex items-center justify-center shrink-0 border ${
                    selecionado
                      ? 'bg-ifpb-teal border-ifpb-teal text-white'
                      : 'border-gray-300 bg-white'
                  }`}
                >
                  {selecionado && <Check className="w-3 h-3" />}
                </div>
                <div className="min-w-0">
                  <span className="block text-xs font-bold leading-tight">
                    {ind.nome}
                  </span>
                  {ind.descricao && (
                    <span className="block text-[11px] text-gray-500 mt-0.5 leading-snug">
                      {ind.descricao}
                    </span>
                  )}
                </div>
              </button>
            );
          })}
        </div>

        {erroIndicadores && (
          <p className="mt-1.5 text-xs text-ifpb-red flex items-center">
            <AlertTriangle className="w-3.5 h-3.5 mr-1 shrink-0" />
            {erroIndicadores}
          </p>
        )}
      </div>

      {confirmarFecharComAlteracoes && (
        <ConfirmModal
          titulo="Descartar alterações?"
          mensagem="Existem alterações não salvas no Estudo de Caso. Deseja realmente fechar e descartar o que foi digitado?"
          textoConfirmar="Descartar e Fechar"
          textoCancelar="Continuar Editando"
          variante="perigo"
          onConfirmar={fecharSemConfirmar}
          onCancelar={() => setConfirmarFecharComAlteracoes(false)}
        />
      )}

      {confirmarDescarteRascunho && estudoExistente && onExcluirRascunho && (
        <ConfirmModal
          titulo="Descartar Rascunho?"
          mensagem="Tem certeza de que deseja descartar este rascunho de Estudo de Caso? Esta ação não pode ser desfeita."
          textoConfirmar="Descartar Rascunho"
          textoCancelar="Cancelar"
          variante="perigo"
          isLoading={isSubmitting}
          onConfirmar={handleConfirmarDescarteRascunho}
          onCancelar={() => setConfirmarDescarteRascunho(false)}
        />
      )}
    </ModalBase>
  );
};
