import { useEffect, useRef, type RefObject } from 'react';

let modaisComScrollBloqueado = 0;
let overflowOriginalBody = '';

function bloquearScrollBody(): () => void {
  if (typeof document === 'undefined') return () => {};
  if (modaisComScrollBloqueado === 0) {
    overflowOriginalBody = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
  }
  modaisComScrollBloqueado += 1;

  let liberado = false;
  return () => {
    if (liberado) return;
    liberado = true;
    modaisComScrollBloqueado = Math.max(0, modaisComScrollBloqueado - 1);
    if (modaisComScrollBloqueado === 0) {
      document.body.style.overflow = overflowOriginalBody;
    }
  };
}

type HandlerEscape = () => void;
const pilhaEscape: HandlerEscape[] = [];
let ouvinteGlobalRegistrado = false;

function aoPressionarTeclaGlobal(evento: KeyboardEvent): void {
  if (evento.key !== 'Escape' || pilhaEscape.length === 0) return;
  const topo = pilhaEscape[pilhaEscape.length - 1];
  evento.stopPropagation();
  topo();
}

function registrarNaPilhaEscape(handler: HandlerEscape): () => void {
  if (typeof window === 'undefined') return () => {};
  pilhaEscape.push(handler);
  if (!ouvinteGlobalRegistrado) {
    window.addEventListener('keydown', aoPressionarTeclaGlobal);
    ouvinteGlobalRegistrado = true;
  }

  return () => {
    const indice = pilhaEscape.lastIndexOf(handler);
    if (indice !== -1) {
      pilhaEscape.splice(indice, 1);
    }
    if (pilhaEscape.length === 0 && ouvinteGlobalRegistrado) {
      window.removeEventListener('keydown', aoPressionarTeclaGlobal);
      ouvinteGlobalRegistrado = false;
    }
  };
}

export interface OpcoesModalBehavior {
  isOpen: boolean;
  isLoading?: boolean;
  onClose: () => void;
  dialogRef?: RefObject<HTMLElement | null>;
}

/**
 * Gerencia bloqueio de scroll com contagem de referências (suporta modais empilhados),
 * fechamento via Escape apenas no modal do topo e restauração de foco ao elemento acionador.
 */
export function useModalBehavior({
  isOpen,
  isLoading = false,
  onClose,
  dialogRef,
}: OpcoesModalBehavior): void {
  const onCloseRef = useRef(onClose);
  const isLoadingRef = useRef(isLoading);

  useEffect(() => {
    onCloseRef.current = onClose;
    isLoadingRef.current = isLoading;
  }, [onClose, isLoading]);

  useEffect(() => {
    if (!isOpen) return;

    const elementoAnterior =
      typeof document !== 'undefined' ? (document.activeElement as HTMLElement | null) : null;

    const liberarScroll = bloquearScrollBody();
    const removerEscape = registrarNaPilhaEscape(() => {
      if (!isLoadingRef.current) {
        onCloseRef.current();
      }
    });

    const timerFoco = window.setTimeout(() => {
      const container = dialogRef?.current;
      if (!container) return;
      if (!container.contains(document.activeElement)) {
        container.focus();
      }
    }, 0);

    return () => {
      window.clearTimeout(timerFoco);
      removerEscape();
      liberarScroll();
      if (elementoAnterior && typeof elementoAnterior.focus === 'function' && elementoAnterior.isConnected) {
        elementoAnterior.focus();
      }
    };
  }, [isOpen, dialogRef]);
}
