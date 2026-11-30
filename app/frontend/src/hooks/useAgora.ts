import { useEffect, useState } from 'react';

/**
 * Relógio reativo: re-renderiza a cada {@code intervaloMs} para que regras dependentes do tempo
 * (ex.: janela de edição de 24h) sejam reavaliadas sem recarregar a tela.
 * Quando {@code ateTimestampMs} é {@code null} ou já expirou, nenhum timer permanece ativo.
 */
export function useAgora(intervaloMs = 30_000, ateTimestampMs?: number | null): number {
  const [agora, setAgora] = useState<number>(() => Date.now());
  useEffect(() => {
    if (ateTimestampMs === null) return;
    if (ateTimestampMs !== undefined && Date.now() > ateTimestampMs) {
      return;
    }
    const id = setInterval(() => {
      const atual = Date.now();
      setAgora(atual);
      if (ateTimestampMs !== undefined && atual > ateTimestampMs) {
        clearInterval(id);
      }
    }, intervaloMs);
    return () => clearInterval(id);
  }, [intervaloMs, ateTimestampMs]);
  return agora;
}
