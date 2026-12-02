/**
 * Utilitários de máscara e validação para período letivo / semestre acadêmico
 * no formato estrito AAAA.1 ou AAAA.2 (ex.: 2026.1, 2026.2).
 */

const ANO_MINIMO = 1900;
const ANO_MAXIMO = 2100;
const REGEX_PERIODO_LETIVO = /^(\d{4})\.([12])$/;

/**
 * Remove letras/símbolos e aplica a máscara AAAA.1 ou AAAA.2.
 * O 5º dígito aceita exclusivamente '1' ou '2'.
 */
export function formatarPeriodoLetivo(valor: string | null | undefined): string {
  if (!valor) return '';
  const digitos = valor.replace(/\D/g, '');
  if (!digitos) return '';

  const ano = digitos.slice(0, 4);
  if (digitos.length <= 4) {
    return valor.endsWith('.') && ano.length === 4 ? `${ano}.` : ano;
  }

  const resto = digitos.slice(4);
  const periodoValido = resto.split('').find((d) => d === '1' || d === '2');
  if (!periodoValido) {
    return `${ano}.`;
  }
  return `${ano}.${periodoValido}`;
}

/**
 * Valida se o período está no formato AAAA.1 ou AAAA.2 com ano plausível.
 * Retorna mensagem de erro específica ou null se válido.
 */
export function validarPeriodoLetivo(
  valor: string | null | undefined,
  opcoes?: { obrigatorio?: boolean; rotulo?: string },
): string | null {
  const rotulo = opcoes?.rotulo ?? 'Período letivo';
  const limpo = (valor ?? '').trim();

  if (!limpo) {
    return opcoes?.obrigatorio ? `${rotulo} é obrigatório (ex.: 2026.1).` : null;
  }

  const match = REGEX_PERIODO_LETIVO.exec(limpo);
  if (!match) {
    return `${rotulo} inválido. Use o formato AAAA.1 ou AAAA.2 (ex.: 2026.1; apenas períodos 1 ou 2).`;
  }

  const ano = Number(match[1]);
  if (ano < ANO_MINIMO || ano > ANO_MAXIMO) {
    return `${rotulo} inválido. O ano deve estar entre ${ANO_MINIMO} e ${ANO_MAXIMO}.`;
  }

  return null;
}

/**
 * Compara dois períodos válidos AAAA.S. Retorna < 0 se a < b, 0 se iguais, > 0 se a > b.
 */
export function compararPeriodoLetivo(a: string, b: string): number {
  const ma = REGEX_PERIODO_LETIVO.exec(a.trim());
  const mb = REGEX_PERIODO_LETIVO.exec(b.trim());
  if (!ma || !mb) return 0;
  const anoDiff = Number(ma[1]) - Number(mb[1]);
  if (anoDiff !== 0) return anoDiff;
  return Number(ma[2]) - Number(mb[2]);
}
