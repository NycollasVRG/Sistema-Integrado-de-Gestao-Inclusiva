/**
 * Utilitários de máscara, normalização e validação algorítmica (módulo 11) de CPF.
 */

export function limparCpf(valor: string | null | undefined): string {
  if (!valor) return '';
  return valor.replace(/\D/g, '').slice(0, 11);
}

export function formatarCpf(valor: string | null | undefined): string {
  const digitos = limparCpf(valor);
  if (!digitos) return '';
  if (digitos.length <= 3) return digitos;
  if (digitos.length <= 6) return `${digitos.slice(0, 3)}.${digitos.slice(3)}`;
  if (digitos.length <= 9) {
    return `${digitos.slice(0, 3)}.${digitos.slice(3, 6)}.${digitos.slice(6)}`;
  }
  return `${digitos.slice(0, 3)}.${digitos.slice(3, 6)}.${digitos.slice(6, 9)}-${digitos.slice(9)}`;
}

export function validarCpf(valor: string | null | undefined): boolean {
  const digitos = limparCpf(valor);
  if (digitos.length !== 11) return false;
  if (/^(\d)\1{10}$/.test(digitos)) return false;

  const calcularDigito = (tamanho: number, pesoInicial: number): number => {
    let soma = 0;
    for (let i = 0; i < tamanho; i++) {
      soma += Number(digitos[i]) * (pesoInicial - i);
    }
    const resto = soma % 11;
    return resto < 2 ? 0 : 11 - resto;
  };

  const d1 = calcularDigito(9, 10);
  if (d1 !== Number(digitos[9])) return false;

  const d2 = calcularDigito(10, 11);
  return d2 === Number(digitos[10]);
}
