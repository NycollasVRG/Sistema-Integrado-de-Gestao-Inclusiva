/**
 * Utilitários de máscara e validação para telefones no padrão brasileiro:
 * - Fixo (10 dígitos): (XX) XXXX-XXXX
 * - Celular (11 dígitos): (XX) XXXXX-XXXX
 */

export function limparTelefone(valor: string | null | undefined): string {
  if (!valor) return '';
  return valor.replace(/\D/g, '').slice(0, 11);
}

export function formatarTelefoneBr(valor: string | null | undefined): string {
  const digitos = limparTelefone(valor);
  if (!digitos) return '';
  if (digitos.length <= 2) return `(${digitos}`;
  if (digitos.length <= 6) {
    return `(${digitos.slice(0, 2)}) ${digitos.slice(2)}`;
  }
  if (digitos.length <= 10) {
    return `(${digitos.slice(0, 2)}) ${digitos.slice(2, 6)}-${digitos.slice(6)}`;
  }
  return `(${digitos.slice(0, 2)}) ${digitos.slice(2, 7)}-${digitos.slice(7)}`;
}

/**
 * Valida se o telefone segue o padrão brasileiro (10 dígitos fixo ou 11 dígitos celular com DDD).
 * Retorna mensagem de erro específica ou null se válido.
 */
export function validarTelefoneBr(
  valor: string | null | undefined,
  opcoes?: { obrigatorio?: boolean; rotulo?: string },
): string | null {
  const rotulo = opcoes?.rotulo ?? 'Telefone';
  const bruto = (valor ?? '').trim();

  if (!bruto) {
    return opcoes?.obrigatorio ? `${rotulo} é obrigatório.` : null;
  }

  if (/[^0-9()\s-]/.test(bruto)) {
    return `${rotulo} inválido: informe apenas números no padrão brasileiro (ex.: (83) 99999-0000).`;
  }

  const digitos = limparTelefone(bruto);
  if (digitos.length < 10 || digitos.length > 11) {
    return `${rotulo} incompleto. Informe DDD + número (ex.: (83) 99999-0000 ou (83) 3222-0000).`;
  }

  if (/^(\d)\1+$/.test(digitos)) {
    return `${rotulo} inválido. Informe um número de telefone real com DDD.`;
  }

  const ddd = Number(digitos.slice(0, 2));
  if (ddd < 11 || ddd > 99) {
    return `${rotulo} inválido: DDD '${digitos.slice(0, 2)}' não é válido no Brasil.`;
  }

  const assinante = digitos.slice(2);
  if (/^(\d)\1+$/.test(assinante)) {
    return `${rotulo} inválido. Informe um número de telefone real.`;
  }

  if (digitos.length === 11 && assinante[0] !== '9') {
    return `${rotulo} celular com 11 dígitos deve começar com 9 após o DDD (ex.: (83) 99999-0000).`;
  }

  if (digitos.length === 10 && !/[2-5]/.test(assinante[0])) {
    return `${rotulo} fixo com 10 dígitos inválido. Para celular, informe o 9º dígito após o DDD.`;
  }

  return null;
}
