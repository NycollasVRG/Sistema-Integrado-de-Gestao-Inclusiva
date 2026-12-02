/**
 * Utilitários de data/hora locais, máscara dd/mm/aaaa (e dd/mm/aaaa hh:mm),
 * conversão ISO <-> BR e validação estrita de ano com 4 dígitos.
 */

export const ANO_DATA_MINIMO = 1900;
export const ANO_DATA_MAXIMO = 2100;

const REGEX_ISO_DATA = /^(\d{4})-(\d{2})-(\d{2})$/;
const REGEX_BR_DATA = /^(\d{2})\/(\d{2})\/(\d{4})$/;
const REGEX_ISO_DATA_HORA = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::\d{2})?$/;
const REGEX_BR_DATA_HORA = /^(\d{2})\/(\d{2})\/(\d{4})\s+(\d{2}):(\d{2})$/;

/**
 * Retorna a data local no formato YYYY-MM-DD.
 * Evita `toISOString().slice(0, 10)`, que usa UTC e, no fuso de Brasília,
 * antecipa a data para o dia seguinte após as 21h.
 */
export function dataLocalISO(data: Date = new Date()): string {
  const ano = data.getFullYear();
  const mes = String(data.getMonth() + 1).padStart(2, '0');
  const dia = String(data.getDate()).padStart(2, '0');
  return `${ano}-${mes}-${dia}`;
}

export function dataHoraLocalISO(data: Date = new Date()): string {
  const dois = (n: number) => String(n).padStart(2, '0');
  return `${dataLocalISO(data)}T${dois(data.getHours())}:${dois(data.getMinutes())}`;
}

/** Aplica máscara dd/mm/aaaa aceitando apenas dígitos (máximo 8 dígitos / 4 no ano). */
export function formatarMascaraDataBr(valor: string): string {
  const digitos = valor.replace(/\D/g, '').slice(0, 8);
  if (digitos.length <= 2) return digitos;
  if (digitos.length <= 4) return `${digitos.slice(0, 2)}/${digitos.slice(2)}`;
  return `${digitos.slice(0, 2)}/${digitos.slice(2, 4)}/${digitos.slice(4)}`;
}

/** Aplica máscara dd/mm/aaaa hh:mm aceitando apenas dígitos (máximo 12 dígitos / 4 no ano). */
export function formatarMascaraDataHoraBr(valor: string): string {
  const digitos = valor.replace(/\D/g, '').slice(0, 12);
  if (digitos.length <= 2) return digitos;
  if (digitos.length <= 4) return `${digitos.slice(0, 2)}/${digitos.slice(2)}`;
  if (digitos.length <= 8) return `${digitos.slice(0, 2)}/${digitos.slice(2, 4)}/${digitos.slice(4)}`;
  if (digitos.length <= 10) {
    return `${digitos.slice(0, 2)}/${digitos.slice(2, 4)}/${digitos.slice(4, 8)} ${digitos.slice(8)}`;
  }
  return `${digitos.slice(0, 2)}/${digitos.slice(2, 4)}/${digitos.slice(4, 8)} ${digitos.slice(8, 10)}:${digitos.slice(10)}`;
}

function dataCalendarioExiste(ano: number, mes: number, dia: number): boolean {
  if (mes < 1 || mes > 12 || dia < 1 || dia > 31) return false;
  const d = new Date(ano, mes - 1, dia);
  return d.getFullYear() === ano && d.getMonth() === mes - 1 && d.getDate() === dia;
}

/** Converte YYYY-MM-DD para dd/mm/aaaa; se já estiver em formato parcial/BR, mantém. */
export function dataIsoParaBr(valor?: string | null): string {
  if (!valor) return '';
  const limpo = valor.trim();
  const match = REGEX_ISO_DATA.exec(limpo);
  if (!match) return limpo;
  return `${match[3]}/${match[2]}/${match[1]}`;
}

/** Converte dd/mm/aaaa (ou YYYY-MM-DD válido) para YYYY-MM-DD, ou retorna null se inválida. */
export function dataBrParaIso(valor?: string | null): string | null {
  if (!valor) return null;
  const limpo = valor.trim();

  const matchIso = REGEX_ISO_DATA.exec(limpo);
  if (matchIso) {
    const ano = Number(matchIso[1]);
    const mes = Number(matchIso[2]);
    const dia = Number(matchIso[3]);
    if (ano < ANO_DATA_MINIMO || ano > ANO_DATA_MAXIMO) return null;
    return dataCalendarioExiste(ano, mes, dia) ? limpo : null;
  }

  const matchBr = REGEX_BR_DATA.exec(limpo);
  if (!matchBr) return null;

  const dia = Number(matchBr[1]);
  const mes = Number(matchBr[2]);
  const ano = Number(matchBr[3]);
  if (ano < ANO_DATA_MINIMO || ano > ANO_DATA_MAXIMO) return null;
  if (!dataCalendarioExiste(ano, mes, dia)) return null;

  return `${matchBr[3]}-${matchBr[2]}-${matchBr[1]}`;
}

/** Converte YYYY-MM-DDTHH:mm(:ss) para dd/mm/aaaa hh:mm; mantém texto parcial se não for ISO. */
export function dataHoraIsoParaBr(valor?: string | null): string {
  if (!valor) return '';
  const limpo = valor.trim();
  const match = REGEX_ISO_DATA_HORA.exec(limpo);
  if (!match) return limpo;
  return `${match[3]}/${match[2]}/${match[1]} ${match[4]}:${match[5]}`;
}

/** Converte dd/mm/aaaa hh:mm (ou ISO válido) para YYYY-MM-DDTHH:mm, ou retorna null se inválido. */
export function dataHoraBrParaIso(valor?: string | null): string | null {
  if (!valor) return null;
  const limpo = valor.trim();

  const matchIso = REGEX_ISO_DATA_HORA.exec(limpo);
  if (matchIso) {
    const ano = Number(matchIso[1]);
    const mes = Number(matchIso[2]);
    const dia = Number(matchIso[3]);
    const hora = Number(matchIso[4]);
    const min = Number(matchIso[5]);
    if (ano < ANO_DATA_MINIMO || ano > ANO_DATA_MAXIMO) return null;
    if (!dataCalendarioExiste(ano, mes, dia)) return null;
    if (hora < 0 || hora > 23 || min < 0 || min > 59) return null;
    return `${matchIso[1]}-${matchIso[2]}-${matchIso[3]}T${matchIso[4]}:${matchIso[5]}`;
  }

  const matchBr = REGEX_BR_DATA_HORA.exec(limpo);
  if (!matchBr) return null;

  const dia = Number(matchBr[1]);
  const mes = Number(matchBr[2]);
  const ano = Number(matchBr[3]);
  const hora = Number(matchBr[4]);
  const min = Number(matchBr[5]);

  if (ano < ANO_DATA_MINIMO || ano > ANO_DATA_MAXIMO) return null;
  if (!dataCalendarioExiste(ano, mes, dia)) return null;
  if (hora < 0 || hora > 23 || min < 0 || min > 59) return null;

  return `${matchBr[3]}-${matchBr[2]}-${matchBr[1]}T${matchBr[4]}:${matchBr[5]}`;
}

export interface OpcoesValidacaoData {
  obrigatoria?: boolean;
  permitirFutura?: boolean;
  anoMinimo?: number;
  anoMaximo?: number;
  rotulo?: string;
}

/**
 * Valida um campo de data (aceitando valor em ISO YYYY-MM-DD ou texto mascarado dd/mm/aaaa).
 * Retorna mensagem específica ou null se válido.
 */
export function validarDataCampo(
  valor: string | null | undefined,
  opcoes?: OpcoesValidacaoData,
): string | null {
  const rotulo = opcoes?.rotulo ?? 'Data';
  const anoMin = opcoes?.anoMinimo ?? ANO_DATA_MINIMO;
  const anoMax = opcoes?.anoMaximo ?? ANO_DATA_MAXIMO;
  const limpo = (valor ?? '').trim();

  if (!limpo) {
    return opcoes?.obrigatoria ? `${rotulo} é obrigatória (formato dd/mm/aaaa).` : null;
  }

  const iso = dataBrParaIso(limpo);
  if (!iso) {
    const matchBr = REGEX_BR_DATA.exec(limpo);
    if (matchBr) {
      const ano = Number(matchBr[3]);
      if (ano < anoMin || ano > anoMax) {
        return `${rotulo} inválida: o ano deve ter 4 dígitos entre ${anoMin} e ${anoMax}.`;
      }
      return `${rotulo} inválida: a data ${limpo} não existe no calendário.`;
    }
    return `${rotulo} incompleta ou inválida. Use o formato dd/mm/aaaa (ex.: 15/03/2026).`;
  }

  const ano = Number(iso.slice(0, 4));
  if (ano < anoMin || ano > anoMax) {
    return `${rotulo} inválida: o ano deve ter 4 dígitos entre ${anoMin} e ${anoMax}.`;
  }

  if (opcoes?.permitirFutura === false && iso > dataLocalISO()) {
    return `${rotulo} não pode ser uma data futura.`;
  }

  return null;
}

/**
 * Valida um campo de data e hora (aceitando ISO YYYY-MM-DDTHH:mm ou dd/mm/aaaa hh:mm).
 */
export function validarDataHoraCampo(
  valor: string | null | undefined,
  opcoes?: OpcoesValidacaoData,
): string | null {
  const rotulo = opcoes?.rotulo ?? 'Data e hora';
  const anoMin = opcoes?.anoMinimo ?? ANO_DATA_MINIMO;
  const anoMax = opcoes?.anoMaximo ?? ANO_DATA_MAXIMO;
  const limpo = (valor ?? '').trim();

  if (!limpo) {
    return opcoes?.obrigatoria ? `${rotulo} é obrigatória (formato dd/mm/aaaa hh:mm).` : null;
  }

  const iso = dataHoraBrParaIso(limpo);
  if (!iso) {
    const matchBr = REGEX_BR_DATA_HORA.exec(limpo);
    if (matchBr) {
      const ano = Number(matchBr[3]);
      const hora = Number(matchBr[4]);
      const min = Number(matchBr[5]);
      if (ano < anoMin || ano > anoMax) {
        return `${rotulo} inválida: o ano deve ter 4 dígitos entre ${anoMin} e ${anoMax}.`;
      }
      if (hora > 23 || min > 59) {
        return `${rotulo} inválida: informe um horário entre 00:00 e 23:59.`;
      }
      return `${rotulo} inválida: a data informada não existe no calendário.`;
    }
    return `${rotulo} incompleta ou inválida. Use o formato dd/mm/aaaa hh:mm (ex.: 15/03/2026 14:30).`;
  }

  const ano = Number(iso.slice(0, 4));
  if (ano < anoMin || ano > anoMax) {
    return `${rotulo} inválida: o ano deve ter 4 dígitos entre ${anoMin} e ${anoMax}.`;
  }

  return null;
}
