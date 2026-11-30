/** Resposta de GET /api/notificacoes e /api/notificacoes/minhas (NotificacaoResponseDTO do back-end). */
export interface NotificacaoResponseDTO {
  id: string;
  perfilDestinatario: string;
  usuarioDestinatarioId?: string | null;
  alunoId?: string | null;
  titulo: string;
  mensagem: string;
  /** Caminho de API, ex.: `/api/peis/aluno/{alunoId}` ou `/api/atas/{ataId}`. */
  linkReferencia?: string | null;
  lida: boolean;
  criadoEm: string;
}
