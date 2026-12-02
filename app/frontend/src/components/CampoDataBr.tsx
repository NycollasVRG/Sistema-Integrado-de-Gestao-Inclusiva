import React, { useRef } from 'react';
import { Calendar } from 'lucide-react';
import {
  ANO_DATA_MAXIMO,
  ANO_DATA_MINIMO,
  dataBrParaIso,
  dataHoraBrParaIso,
  dataHoraIsoParaBr,
  dataIsoParaBr,
  formatarMascaraDataBr,
  formatarMascaraDataHoraBr,
} from '../utils/data';

export interface CampoDataBrProps {
  id?: string;
  value: string;
  onChange: (valor: string) => void;
  disabled?: boolean;
  className?: string;
  placeholder?: string;
  maxIso?: string;
  minIso?: string;
  'aria-invalid'?: boolean;
  'aria-describedby'?: string;
}

/**
 * Campo de data com máscara estrita dd/mm/aaaa (apenas números, ano de 4 dígitos)
 * e botão discreto de calendário nativo limitado entre 1900 e 2100.
 *
 * Emite YYYY-MM-DD quando a data está completa e válida, "" quando vazio,
 * ou o texto mascarado parcial/inválido para que o formulário exiba o erro específico.
 */
export const CampoDataBr: React.FC<CampoDataBrProps> = ({
  id,
  value,
  onChange,
  disabled = false,
  className = '',
  placeholder = 'dd/mm/aaaa',
  maxIso = `${ANO_DATA_MAXIMO}-12-31`,
  minIso = `${ANO_DATA_MINIMO}-01-01`,
  'aria-invalid': ariaInvalid,
  'aria-describedby': ariaDescribedBy,
}) => {
  const pickerRef = useRef<HTMLInputElement | null>(null);
  const textoExibido = dataIsoParaBr(value);
  const valorIsoValido = dataBrParaIso(value) ?? '';

  const handleTextoChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const mascarado = formatarMascaraDataBr(e.target.value);
    if (!mascarado) {
      onChange('');
      return;
    }
    const iso = dataBrParaIso(mascarado);
    onChange(iso ?? mascarado);
  };

  const abrirCalendario = () => {
    if (disabled || !pickerRef.current) return;
    const input = pickerRef.current as HTMLInputElement & { showPicker?: () => void };
    if (typeof input.showPicker === 'function') {
      try {
        input.showPicker();
        return;
      } catch {
        // Fallback para navegadores sem suporte a showPicker
      }
    }
    input.focus();
    input.click();
  };

  return (
    <div className="relative">
      <input
        id={id}
        type="text"
        inputMode="numeric"
        maxLength={10}
        value={textoExibido}
        disabled={disabled}
        onChange={handleTextoChange}
        placeholder={placeholder}
        aria-invalid={ariaInvalid}
        aria-describedby={ariaDescribedBy}
        className={`${className} pr-9`}
      />
      <input
        ref={pickerRef}
        type="date"
        tabIndex={-1}
        aria-hidden="true"
        min={minIso}
        max={maxIso}
        value={valorIsoValido}
        disabled={disabled}
        onChange={(e) => onChange(e.target.value)}
        className="sr-only"
      />
      <button
        type="button"
        tabIndex={-1}
        disabled={disabled}
        onClick={abrirCalendario}
        title="Abrir calendário"
        aria-label="Abrir calendário"
        className="absolute right-2.5 top-1/2 -translate-y-1/2 p-1 text-gray-400 hover:text-ifpb-teal disabled:opacity-50 cursor-pointer"
      >
        <Calendar className="w-4 h-4" />
      </button>
    </div>
  );
};

export interface CampoDataHoraBrProps {
  id?: string;
  value: string;
  onChange: (valor: string) => void;
  disabled?: boolean;
  className?: string;
  placeholder?: string;
  'aria-invalid'?: boolean;
  'aria-describedby'?: string;
}

/**
 * Campo de data e hora com máscara estrita dd/mm/aaaa hh:mm (apenas números, ano de 4 dígitos)
 * e botão discreto de seletor nativo limitado entre 1900 e 2100.
 */
export const CampoDataHoraBr: React.FC<CampoDataHoraBrProps> = ({
  id,
  value,
  onChange,
  disabled = false,
  className = '',
  placeholder = 'dd/mm/aaaa hh:mm',
  'aria-invalid': ariaInvalid,
  'aria-describedby': ariaDescribedBy,
}) => {
  const pickerRef = useRef<HTMLInputElement | null>(null);
  const textoExibido = dataHoraIsoParaBr(value);
  const valorIsoValido = dataHoraBrParaIso(value) ?? '';

  const handleTextoChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const mascarado = formatarMascaraDataHoraBr(e.target.value);
    if (!mascarado) {
      onChange('');
      return;
    }
    const iso = dataHoraBrParaIso(mascarado);
    onChange(iso ?? mascarado);
  };

  const abrirSeletor = () => {
    if (disabled || !pickerRef.current) return;
    const input = pickerRef.current as HTMLInputElement & { showPicker?: () => void };
    if (typeof input.showPicker === 'function') {
      try {
        input.showPicker();
        return;
      } catch {
        // Fallback
      }
    }
    input.focus();
    input.click();
  };

  return (
    <div className="relative">
      <input
        id={id}
        type="text"
        inputMode="numeric"
        maxLength={16}
        value={textoExibido}
        disabled={disabled}
        onChange={handleTextoChange}
        placeholder={placeholder}
        aria-invalid={ariaInvalid}
        aria-describedby={ariaDescribedBy}
        className={`${className} pr-9`}
      />
      <input
        ref={pickerRef}
        type="datetime-local"
        tabIndex={-1}
        aria-hidden="true"
        min={`${ANO_DATA_MINIMO}-01-01T00:00`}
        max={`${ANO_DATA_MAXIMO}-12-31T23:59`}
        value={valorIsoValido}
        disabled={disabled}
        onChange={(e) => onChange(e.target.value)}
        className="sr-only"
      />
      <button
        type="button"
        tabIndex={-1}
        disabled={disabled}
        onClick={abrirSeletor}
        title="Selecionar data e hora"
        aria-label="Selecionar data e hora"
        className="absolute right-2.5 top-1/2 -translate-y-1/2 p-1 text-gray-400 hover:text-ifpb-teal disabled:opacity-50 cursor-pointer"
      >
        <Calendar className="w-4 h-4" />
      </button>
    </div>
  );
};
