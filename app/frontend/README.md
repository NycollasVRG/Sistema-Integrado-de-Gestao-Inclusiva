# SIGI / CLAI — Documentação Técnica do Front-end

Documentação técnica oficial e **Fonte da Verdade** da aplicação Single Page Application (SPA) do **Sistema Integrado de Gestão Inclusiva (SIGI)** da **Coordenação Local de Acessibilidade e Inclusão (CLAI)** do Instituto Federal da Paraíba (IFPB) — Campus Cajazeiras.

Este documento foi projetado especificamente para servir como guia de contexto para **Agentes de IA** e desenvolvedores de software, permitindo criar, manter e refatorar funcionalidades com precisão cirúrgica, contratos rígidos e zero alucinação.

- Código-fonte do front-end: [`app/frontend`](.)
- Documentação da API Back-end (Spring Boot): [`app/backend/README.md`](../backend/README.md)
- Guia de execução integrada via Docker: [`DOCKER_GUIDE.md`](../../DOCKER_GUIDE.md)
- Visão geral do repositório: [`README.md`](../../README.md)

---

## Sumário

1. [Visão Geral & Stack Tecnológica](#1-visão-geral--stack-tecnológica)
2. [Arquitetura & Árvore de Diretórios](#2-arquitetura--árvore-de-diretórios)
3. [Padrões de Código & Convenções (Regras para o Agente)](#3-padrões-de-código--convenções-regras-para-o-agente)
4. [Roteamento, Autenticação & Controle de Acesso](#4-roteamento-autenticação--controle-de-acesso)
5. [Integração com API & Gerenciamento de Estado](#5-integração-com-api--gerenciamento-de-estado)
6. [Formulários, Validações & Feedback Visual](#6-formulários-validações--feedback-visual)
7. [Guia Passo a Passo para Novas Features (Playbook do Agente)](#7-guia-passo-a-passo-para-novas-features-playbook-do-agente)
8. [Comandos de Execução & Variáveis de Ambiente](#8-comandos-de-execução--variáveis-de-ambiente)

---

## 1. Visão Geral & Stack Tecnológica

### Propósito da Aplicação

O front-end do **SIGI / CLAI** é a interface web corporativa que centraliza o acolhimento, triagem e acompanhamento pedagógico de estudantes com necessidades específicas atendidos pela CLAI/NAPNE do IFPB. Suas responsabilidades incluem:

- **Telas Iniciais por Cargo (`/inicio/*`):** Painéis dedicados para `ADMIN`, `COORDENADOR`, `CLAI_PSICOPEDAGOGO`, `PROFESSOR` e `ALUNO_APOIADOR`, com indicadores, atalhos rápidos e busca de estudantes.
- **Gestão de Estudantes (US 12):** Listagem com busca incremental (debounce), filtros combinados (curso, turma, tag de dificuldade e status ativo/inativo), cadastro, edição cadastral e inativação lógica (`INATIVO` / `EVADIDO`).
- **Ficha do Estudante / Prontuário Unificado (US 09):** Visão consolidada dos dados cadastrais, históricos sensíveis protegidos por RBAC/LGPD, anexos/laudos médicos, atas de reunião e linha do tempo cronológica.
- **Estudo de Caso Multidisciplinar & Plano de Ação (Anexo II):** Registro versionado de Estudo de Caso (`RASCUNHO`, `ATIVO`, `ENCERRADO`) com reabertura auditada, controle de acesso a laudos por cargo e Plano de Ação da CLAI.
- **Planejamento Pedagógico (PEI, PEA & RAI/RAE — Anexos III e V):** Elaboração de PEI, Planos de Ensino Adaptados por disciplina (PEA) e Relatórios de Acompanhamento Individualizado (RAI/RAE) com notificação automática em caso de regressão.
- **Atas de Reunião e Termos Aditivos (US 08):** Fluxo em etapas (rascunho, documento assinado, assinaturas digitais com hash e finalização imutável com emissão de Termo Aditivo).
- **Indicações e Triagem (US 10):** Envio de indicações pedagógicas e painel de aprovação/rejeição pela equipe CLAI.
- **Adaptação de Provas via IA — DUA (US 07):** Envio de prova com minimização de dados (LGPD), preview editável por questão e download em HTML/TXT.
- **Dashboard de Alertas Inteligentes (US 05):** Monitoramento de evasão, retenção e incoerências avaliativas com filtros e histórico de tratativas.
- **Administração, Cargos, Vínculos e Auditoria (US 06):** Gestão de usuários, CRUD de cargos com nível padrão LGPD, vinculação estudante-profissional e trilha de auditoria somente leitura.

---

### Stack Tecnológica Detalhada

As ferramentas e versões abaixo foram extraídas diretamente dos arquivos de configuração oficiais ([`package.json`](package.json), [`tsconfig.app.json`](tsconfig.app.json), [`vite.config.ts`](vite.config.ts) e [`Dockerfile`](Dockerfile)):

| Categoria | Tecnologia | Versão Exata | Papel e Observações no Projeto |
| :--- | :--- | :--- | :--- |
| **Framework UI** | React | `^19.2.8` | Biblioteca base de componentes declarativos (React 19). |
| **Renderizador** | React DOM | `^19.2.8` | Acoplado via `createRoot` em `src/main.tsx`. |
| **Linguagem** | TypeScript | `~6.0.2` | Configurado com Target ES2023, Bundler resolution, `verbatimModuleSyntax: true` e `erasableSyntaxOnly: true`. |
| **Build Tool / Bundler** | Vite | `^8.3.0` | Servidor de desenvolvimento rápido e bundler de produção com proxy reverso local de `/api`. |
| **Plugin React** | `@vitejs/plugin-react` | `^6.1.1` | Fast Refresh e integração JSX/TSX utilizando parser Oxc. |
| **Estilização** | Tailwind CSS | `^3.4.19` | Utility-first CSS com paleta estendida da identidade visual do IFPB. |
| **Processador CSS** | PostCSS | `^8.5.29` | Pipeline de compilação CSS acoplado ao Tailwind. |
| **Prefixer CSS** | Autoprefixer | `^10.6.1` | Injeção de vendor prefixes para compatibilidade de browsers. |
| **Ícones** | Lucide React | `^1.55.0` | Biblioteca exclusiva de ícones vetoriais SVG acessíveis. |
| **Roteamento** | React Router DOM | `^7.18.4` | Roteador SPA declarativo baseado em `BrowserRouter`, `Routes`, `Route`, `useNavigate` e `useLocation`. |
| **Linter Estático** | Oxlint | `^1.81.0` | Linter estático em Rust configurado com regras para React, TypeScript e Oxc em `.oxlintrc.json`. |
| **Cliente HTTP** | `fetch` Nativo | *Nativo* | Wrapper `apiFetch` em `src/services/apiClient.ts` com tratamento padronizado de erros RFC 9457 (`ApiProblem`). *(Axios não utilizado)*. |
| **Gerenciamento de Estado** | React Hooks & Context | *Nativo* | Estado de autenticação global em `AuthContext`, hooks reutilizáveis em `src/hooks/` e orquestração de prontuário em `App.tsx`. *(Redux/Zustand não adotados)*. |
| **Formulários & Validação** | React Controlado | *Nativo* | Formulários controlados (`value` + `onChange`), validações manuais síncronas e mapeamento de erros da API. *(React Hook Form / Zod não adotados)*. |
| **Servidor de Produção** | Nginx Alpine | `1.27-alpine` | Imagem de runtime Docker que serve assets estáticos e atua como proxy reverso para `/api/` do backend. |
| **Testes Automatizados** | — | — | **Não implementado / Pendente de padronização** *(recomendado: Vitest + Testing Library)*. |

---

## 2. Arquitetura & Árvore de Diretórios

### Árvore da Pasta `src/`

```text
app/frontend/src/
├── assets/                          # Ativos estáticos compilados (brasão IFPB, SVGs)
├── components/                      # Componentes reutilizáveis, formulários e modais
│   ├── inicio/                      # Cards KPI, banners e lista rápida das telas iniciais
│   ├── ConfirmModal.tsx             # Modal genérico de confirmação para ações destrutivas/descarte
│   ├── DropdownNotificacoes.tsx     # Central de notificações no cabeçalho (TA3.3)
│   ├── FormularioEstudoDeCaso.tsx   # Formulário versionado de Estudo de Caso (Rascunho/Concluído)
│   ├── FormularioIndicacao.tsx      # Formulário de indicação pedagógica (US 10)
│   ├── FormularioPea.tsx            # Formulário de Plano de Ensino Adaptado (Anexo III)
│   ├── FormularioPei.tsx            # Formulário de Plano Educacional Individualizado (Anexo III)
│   ├── FormularioPlanoAcao.tsx      # Formulário do Plano de Ação da CLAI (Anexo II)
│   ├── FormularioRai.tsx            # Formulário de RAI/RAE (Anexo V)
│   ├── HeaderIFPB.tsx               # Cabeçalho institucional com notificações e controle de sessão
│   ├── LayoutAutenticado.tsx        # Shell autenticado com SidebarMenu e área principal
│   ├── ModalAta.tsx                 # Modal de registro, assinaturas e finalização de atas (US 08)
│   ├── ModalBase.tsx                # Modal base acessível integrado ao useModalBehavior
│   ├── ModalDetalheAta.tsx          # Detalhe somente leitura da ata e emissão de Termo Aditivo
│   ├── ModalDetalheAtendimento.tsx  # Visualização/edição de atendimento na janela de 24h
│   ├── ModalDetalheRai.tsx          # Visualização detalhada de RAI/RAE pela timeline
│   ├── ModalNovoAtendimento.tsx     # Registro de atendimento com rascunho automático offline
│   ├── ModalNovoEstudo.tsx          # Criação rápida de rascunho/estudo a partir do prontuário
│   ├── PreviewAdaptacaoDua.tsx      # Preview editável por questão da prova adaptada DUA (US 07)
│   ├── ProntuarioQuickActions.tsx   # Barra de atalhos rápidos do prontuário
│   ├── RotaProtegida.tsx            # Guard de autenticação e autorização para rotas privadas
│   ├── SecaoAtasReuniao.tsx         # Listagem de atas vinculadas ao prontuário do estudante
│   ├── SecaoProntuarioRbac.tsx      # Históricos sensíveis e anexos protegidos por RBAC/LGPD
│   ├── SidebarMenu.tsx              # Navegação lateral filtrada por cargo e permissões
│   ├── StudentHeader.tsx            # Cabeçalho da ficha do discente (nome, matrícula, tags)
│   ├── TelaAluno.tsx                # Aba principal do prontuário e acesso aos documentos vigentes
│   ├── Timeline.tsx                 # Linha do tempo cronológica de eventos do estudante
│   └── ToastAlert.tsx               # Notificações flutuantes acessíveis (aria-live)
├── config/
│   └── featureFlags.ts              # API_URL e flag USE_LOCAL_FALLBACK
├── contexts/
│   └── AuthContext.tsx              # Provedor global de sessão JWT, permissões RBAC e sincronia entre abas
├── hooks/
│   ├── useAgora.ts                  # Relógio reativo com desligamento automático após expiração
│   └── useModalBehavior.ts          # Bloqueio de scroll (ref-count), pilha LIFO de Escape e foco
├── pages/                           # Visões completas de rota
│   ├── inicio/                      # InicioAdmin, InicioCoordenador, InicioPsicopedagogo, InicioProfessor, InicioAlunoApoiador
│   ├── AdaptacaoDua.tsx             # Envio e revisão de adaptação DUA de provas (US 07)
│   ├── DashboardAlertas.tsx         # Dashboard de alertas inteligentes e tratativas (US 05)
│   ├── FormularioEstudante.tsx      # Cadastro e edição cadastral de estudantes (US 12)
│   ├── GestaoEstudantes.tsx         # Catálogo paginado de estudantes com busca e filtros (US 12)
│   ├── IndicarEstudante.tsx         # Página de indicação pedagógica de estudante (US 10)
│   ├── Login.tsx                    # Tela de autenticação no SIGI-CLAI
│   ├── PainelAdminAuditoria.tsx     # Trilha imutável de auditoria somente leitura (US 06)
│   ├── PainelCargos.tsx             # CRUD de cargos institucionais e padrões LGPD
│   ├── PainelUsuarios.tsx           # CRUD de usuários, perfis e permissões LGPD
│   ├── PainelVinculosEstudantes.tsx # Vinculação de estudantes a professores e cargos
│   └── TriagemIndicacoes.tsx        # Fila de triagem e decisão de indicações (US 10)
├── services/                        # Camada de comunicação HTTP via apiFetch (RFC 9457)
│   ├── alunoService.ts
│   ├── anexoService.ts
│   ├── apiClient.ts
│   ├── ataService.ts
│   ├── auditoriaService.ts
│   ├── authService.ts
│   ├── authSessao.ts
│   ├── cargoService.ts
│   ├── dashboardAlertaService.ts
│   ├── dossieService.ts
│   ├── duaService.ts
│   ├── estudoDeCasoService.ts
│   ├── gestaoEstudantesService.ts
│   ├── indicacaoService.ts
│   ├── notificacaoService.ts
│   ├── peaService.ts
│   ├── peiService.ts
│   ├── planoAcaoService.ts
│   ├── prontuarioService.ts
│   ├── raiService.ts
│   ├── rascunhoAtendimentoService.ts
│   ├── timelineService.ts
│   ├── usuarioService.ts
│   └── vinculoService.ts
├── types/                           # Contratos TypeScript e DTOs espelhando o backend
├── utils/                           # Utilitários puros (data, atendimento, dashboardAlertas, dua, impressaoAnexosClai, indicacao, mensagensErro, rotasPorCargo)
├── App.tsx                          # Roteador principal, carregamento por sub-rota e orquestração do prontuário
├── index.css                        # Estilos globais e diretivas @tailwind
└── main.tsx                         # Ponto de entrada React com StrictMode e BrowserRouter
```

---

### Responsabilidades por Diretório

| Diretório | Responsabilidade | O que DEVE conter | O que NÃO DEVE conter |
| :--- | :--- | :--- | :--- |
| `src/assets/` | Ativos estáticos | Imagens PNG, SVGs institucionais, ícones fixos | Código TypeScript, arquivos CSS soltos |
| `src/components/` | Componentes reutilizáveis | Modais, formulários, headers, menus, elementos de layout | Chamadas HTTP `fetch` diretas sem passar por `services/` |
| `src/config/` | Configurações de execução | Constantes derivadas de variáveis de ambiente (`import.meta.env`) | Lógica de negócio, estados ou JSX |
| `src/contexts/` | Contextos globais | Provedores React (ex: `AuthContext.tsx` para sessão e RBAC) | Regras de tela específicas ou markup de página |
| `src/hooks/` | Hooks customizados | Comportamentos reutilizáveis (`useModalBehavior`, `useAgora`) | Chamadas HTTP diretas ou JSX |
| `src/pages/` | Telas de rotas completas | Composição de componentes para compor uma página de rota inteira | Regras de persistência em baixo nível |
| `src/services/` | Camada de integração | Funções ou classes de integração HTTP via `apiFetch`, tratamento de resposta e normalização de DTOs | Elementos visuais JSX ou hooks de UI |
| `src/types/` | Contratos estáticos | Interfaces TypeScript, types e enums que espelham DTOs do backend | Lógica executável ou valores de runtime (exceto types/enums) |
| `src/utils/` | Funções puras | Utilitários determinísticos (ex: datas, normalizações, máscaras) | Efeitos colaterais de rede ou dependência de estado React |

---

### Regra de Ouro: Onde criar novos arquivos

Ao receber comandos para criar novas funcionalidades, o Agente de IA deve seguir rigorosamente a matriz abaixo:

1. **Novos Contratos / DTOs:** Crie em `src/types/<feature>.ts`. Sempre declare interfaces separadas para Request, Response e Update (`<Nome>RequestDTO`, `<Nome>ResponseDTO`, `<Nome>UpdateDTO`).
2. **Novas Chamadas de API:** Crie em `src/services/<feature>Service.ts`. Utilize sempre `apiFetch` de `apiClient.ts` e declare tipagem estrita de retorno.
3. **Novos Componentes ou Modais:** Crie em `src/components/<NomeComponente>.tsx`. Se for um modal, envolva o conteúdo com `<ModalBase>`.
4. **Novas Páginas / Telas:** Crie em `src/pages/<NomeDaPagina>.tsx` e registre a rota correspondente dentro de `<Routes>` em `src/App.tsx`.
5. **Novas Constantes de Ambiente:** Declare a tipagem e exporte em `src/config/featureFlags.ts` a partir de `import.meta.env`.

---

## 3. Padrões de Código & Convenções (Regras para o Agente)

### Convenções de Nomenclatura

- **Componentes React:** `PascalCase.tsx` (ex: `FormularioEstudante.tsx`, `StudentHeader.tsx`, `ConfirmModal.tsx`).
- **Arquivos de Serviço:** `camelCase.ts` (ex: `alunoService.ts`, `timelineService.ts`, `apiClient.ts`) ou classes estáticas `PascalCase` dentro de arquivo camelCase (`gestaoEstudantesService.ts` contendo `GestaoEstudantesService`).
- **Arquivos de Tipos:** `camelCase.ts` (ex: `estudoDeCaso.ts`, `gestaoEstudantes.ts`).
- **Interfaces e Tipos:** `PascalCase` sem prefixo `I` (ex: `EstudanteResumo`, `ModalBaseProps`).
  - DTOs que trafegam na rede **devem** ter o sufixo `DTO` (ex: `PeiRequestDTO`, `PeiResponseDTO`).
- **Variáveis e Funções:** `camelCase` (ex: `carregarEstudosDoAluno`, `sessaoAtual`).
- **Constantes de Módulo:** `UPPER_SNAKE_CASE` (ex: `TAMANHO_PAGINA`, `API_URL`, `USE_LOCAL_FALLBACK`).

---

### Estrutura de Componentes & TypeScript Estrito

> [!IMPORTANT]
> **Obrigatório: `verbatimModuleSyntax`:**
> O arquivo `tsconfig.app.json` ativa `"verbatimModuleSyntax": true`. Isso significa que importações de interfaces e tipos **devem obrigatoriamente** utilizar a palavra-chave `type`:
> ```tsx
> // CORRETO:
> import type { EstudanteResumo } from '../types/gestaoEstudantes';
> import { useState, type FormEvent } from 'react';
> 
> // INCORRETO (gera erro de compilação no build):
> import { EstudanteResumo } from '../types/gestaoEstudantes';
> ```

#### Padrão de Escrita de Componente

Os componentes do projeto adotam tanto `export const Componente: React.FC<Props>` quanto `export function Componente({ ... }: Props)`. Recomenda-se o padrão com `export function` ou `export const` com tipagem explícita de Props logo acima do componente:

```tsx
// Exemplo real extraído de src/components/ModalBase.tsx
import React, { useEffect } from 'react';
import { X } from 'lucide-react';

export interface ModalBaseProps {
  isOpen: boolean;
  onClose: () => void;
  titulo: string;
  subtitulo?: string;
  icone?: React.ReactNode;
  children: React.ReactNode;
  footer?: React.ReactNode;
  maxWidthClass?: string;
  isLoading?: boolean;
}

export const ModalBase: React.FC<ModalBaseProps> = ({
  isOpen,
  onClose,
  titulo,
  subtitulo,
  icone,
  children,
  footer,
  maxWidthClass = 'max-w-2xl',
  isLoading = false,
}) => {
  // Lógica do componente com hooks React
  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4" role="dialog" aria-modal="true">
      {/* Conteúdo */}
    </div>
  );
};
```

- **Named Exports:** Todos os componentes reutilizáveis devem usar *named exports* (`export const ...` ou `export function ...`). O `export default` é reservado exclusivamente para o componente raiz (`App.tsx`).

---

### Estilização & Design System (Tailwind CSS)

O projeto não utiliza CSS Modules nem bibliotecas CSS-in-JS (como styled-components). Toda a estilização é feita via **classes utilitárias do Tailwind CSS**.

#### Paleta Institucional IFPB ([`tailwind.config.js`](tailwind.config.js))

O Tailwind foi configurado com a paleta oficial do IFPB Campus Cajazeiras sob o namespace `ifpb`:

```js
// Configuração em tailwind.config.js
theme: {
  extend: {
    colors: {
      ifpb: {
        teal: '#0F6460',          // Verde-petróleo principal institucional
        tealHover: '#0B4F4C',     // Hover do verde-petróleo
        tealLight: '#E6F0EF',     // Fundo suave de destaque
        green: '#3FA14C',         // Verde bandeira IFPB
        greenHover: '#2E8B3B',     // Hover do verde
        greenLight: '#EBF6EC',     // Tags e badges de sucesso
        breadcrumb: '#EEF1EC',    // Barras de navegação secundárias
        dark: '#424242',          // Tipografia principal
        blue: '#3083EE',          // Links e botões informativos
        red: '#C8102E',           // Ações destrutivas e alertas
      }
    }
  }
}
```

#### Classes Dinâmicas (Sem `clsx` / `tailwind-merge`)

Como `clsx` e `tailwind-merge` **não estão instalados**, classes dinâmicas devem ser compostas com **Template Literals** padrão do JavaScript:

```tsx
// Exemplo real de composição dinâmica em src/components/ToastAlert.tsx
className={`p-4 rounded-xl shadow-lg border flex items-start space-x-3 transition-all duration-300 ${
  toast.tipo === 'sucesso'
    ? 'bg-emerald-50 border-emerald-200 text-emerald-900'
    : toast.tipo === 'erro'
    ? 'bg-red-50 border-red-200 text-red-900'
    : 'bg-amber-50 border-amber-200 text-amber-900'
}`}
```

---

## 4. Roteamento, Autenticação & Controle de Acesso

### Estrutura de Rotas SPA ([`src/App.tsx`](src/App.tsx))

A navegação client-side utiliza `react-router-dom` v7 com `<BrowserRouter>` em [`src/main.tsx`](src/main.tsx). Todas as rotas autenticadas são envolvidas por `<RotaProtegida />` e `<LayoutAutenticado />` em [`src/App.tsx`](src/App.tsx):

| Caminho da Rota | Componente Renderizado | Descrição da Tela |
| :--- | :--- | :--- |
| `/` e `/login` | `<Login />` | Autenticação no SIGI-CLAI (redireciona para `/inicio` quando autenticado). |
| `/inicio` e `/inicio/*` | `<InicioAdmin />`, `<InicioCoordenador />`, `<InicioPsicopedagogo />`, `<InicioProfessor />`, `<InicioAlunoApoiador />` | Tela inicial dedicada por cargo (`rotasPorCargo.ts`). |
| `/estudantes` | `<AreaGestaoEstudantes />` | Catálogo paginado de estudantes com busca e filtros (US 12). |
| `/estudantes/novo` e `/estudantes/:id/editar` | `<FormularioEstudante />` | Cadastro e edição cadastral de estudantes (US 12). |
| `/estudantes/:id/prontuario` | `StudentHeader` + `ProntuarioQuickActions` + `SecaoProntuarioRbac` + `SecaoAtasReuniao` + `Timeline` + `TelaAluno` | Prontuário unificado do estudante em foco. |
| `/estudantes/:id/estudo-de-caso` | `<FormularioEstudoDeCaso />` | Estudo de Caso versionado e laudos vinculados. |
| `/estudantes/:id/plano-acao` | `<FormularioPlanoAcao />` | Plano de Ação da CLAI (Anexo II). |
| `/estudantes/:id/pei` | `<FormularioPei />` | Plano Educacional Individualizado (Anexo III). |
| `/estudantes/:id/pea` | `<FormularioPea />` | Plano de Ensino Adaptado por disciplina (Anexo III). |
| `/estudantes/:id/rai` | `<FormularioRai />` | Relatório de Acompanhamento Individualizado — RAI/RAE (Anexo V). |
| `/indicacoes/nova` e `/triagem` | `<IndicarEstudante />` / `<TriagemIndicacoes />` | Indicação pedagógica e painel de triagem da CLAI (US 10). |
| `/adaptacao-dua` | `<AdaptacaoDua />` | Adaptação DUA de provas via IA com preview editável (US 07). |
| `/dashboard` | `<DashboardAlertas />` | Dashboard de métricas, alertas inteligentes e tratativas (US 05). |
| `/usuarios`, `/cargos`, `/vinculos`, `/admin/auditoria` | `<PainelUsuarios />`, `<PainelCargos />`, `<PainelVinculosEstudantes />`, `<PainelAdminAuditoria />` | Administração de usuários, cargos, vínculos e trilha de auditoria. |
| `/admin/usuarios` e `/admin` | `<Navigate to="/usuarios" replace />` | Rotas legadas redirecionadas para a gestão unificada de usuários. |
| `*` | `<RedirecionarParaInicioDoCargo />` | Redireciona URLs desconhecidas para a tela inicial do cargo autenticado. |

A navegação principal é controlada em [`SidebarMenu.tsx`](src/components/SidebarMenu.tsx), exibindo apenas as rotas permitidas ao perfil e nível de restrição do usuário logado.

---

### Fluxo de Autenticação Client-Side & RBAC ([`src/contexts/AuthContext.tsx`](src/contexts/AuthContext.tsx))

O backend SIGI-CLAI utiliza autenticação stateless com tokens JWT (HS256) validados via Spring Security OAuth2 Resource Server. No front-end, a sessão é gerenciada por [`AuthContext.tsx`](src/contexts/AuthContext.tsx), [`authService.ts`](src/services/authService.ts) e [`authSessao.ts`](src/services/authSessao.ts):

1. **Validação Estrutural e Persistência Controlada:**
   `lerSessao()` valida `token`, `userId` e `role` antes de hidratar a sessão do `localStorage`, e o `AuthContext` sincroniza `login`, `logout` e `localStorage.clear()` entre abas via evento `storage`.
2. **Contrato de Sessão (`SessaoUsuario` em `src/types/auth.ts`):**
   ```ts
   export type Role = 'ADMIN' | 'COORDENADOR' | 'CLAI_PSICOPEDAGOGO' | 'PROFESSOR' | 'ALUNO_APOIADOR';
   export type NivelRestricao = 'SUPER_RESTRICAO' | 'RESTRICAO_MODERADA' | 'ACESSO_FUNCIONAL';

   export interface SessaoUsuario {
     token: string;
     tipoToken: string;
     userId: string;
     nome: string;
      username: string;
     role: Role;
     nivelRestricao: NivelRestricao;
     autorizacaoSaude: boolean;
     tokenVersion: number;
   }
   ```
3. **Injeção do Bearer Token e 401/403:**
   `apiFetch` em `src/services/apiClient.ts` injeta `Authorization: Bearer <token>`, define `Content-Type: application/json` para payloads `string` sem cabeçalho explícito e dispara `notificarSessaoExpirada()` (401) ou `notificarAcessoNegado()` (403 LGPD).
4. **Proteção de Rotas:**
   Todas as rotas internas exigem sessão válida via `<RotaProtegida />` e checagens de perfil/permissão (`podeGerirEstudantes`, `podeGerirAtas`, `podeGerirCargos`, `podeGerirUsuarios`, `podeGerirVinculos`, `podeBaixarLaudo`, etc.).

---

## 5. Integração com API & Gerenciamento de Estado

### Cliente HTTP Central (`src/services/apiClient.ts`)

Todas as requisições HTTP do front-end são padronizadas pelo wrapper `apiFetch`, que intercepta erros e normaliza respostas de falha para o formato da **RFC 9457 (Problem Details)**:

```ts
import type { ProblemDetailRFC9457 } from '../types/estudoDeCaso';
import { API_URL, USE_LOCAL_FALLBACK } from '../config/featureFlags';

export type ApiProblem = ProblemDetailRFC9457;

export async function apiFetch(input: string, init?: RequestInit): Promise<Response> {
  let res: Response;
  try {
    res = await fetch(resolveApiUrl(input), init);
  } catch {
    throw problemaRede(); // status 0, 'Servidor indisponível'
  }
  if (!res.ok) {
    throw await lerProblema(res); // extrai JSON de ProblemDetail do backend
  }
  return res;
}
```

#### Tratamento de URLs e Proxy de Desenvolvimento

- Em desenvolvimento, o arquivo `vite.config.ts` redireciona qualquer requisição iniciada por `/api` para `http://localhost:8080`. Se o backend Spring Boot estiver desligado, o proxy retorna **503 Problem Details** em vez de poluir o terminal.
- Em produção com Docker, o Nginx lê o template `nginx.conf.template` e faz o proxy reverso de `/api/` para `http://backend:8080/api/`.
- A função `resolveApiUrl(input)` em `apiClient.ts` garante que o prefixo `/api` nunca seja duplicado, mesmo se `VITE_API_URL` for configurado com caminho absoluto ou relativo.

---

### Padrão para Criar Novos Serviços

Ao criar um novo serviço de API (ex: `src/services/exemploService.ts`), siga o padrão estático com tratamento tipado:

```ts
// Exemplo canônico de serviço de API no projeto
import { apiFetch } from './apiClient';
import type { ExemploRequestDTO, ExemploResponseDTO } from '../types/exemplo';

export const ExemploService = {
  baseUrl: '/api/exemplos',

  async listarPorAluno(alunoId: string, signal?: AbortSignal): Promise<ExemploResponseDTO[]> {
    const res = await apiFetch(`${this.baseUrl}/aluno/${encodeURIComponent(alunoId)}`, {
      method: 'GET',
      headers: { Accept: 'application/json' },
      signal,
    });
    return (await res.json()) as ExemploResponseDTO[];
  },

  async criar(dto: ExemploRequestDTO): Promise<ExemploResponseDTO> {
    const res = await apiFetch(this.baseUrl, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(dto),
    });
    return (await res.json()) as ExemploResponseDTO[];
  },
};
```

---

### Mecanismo de Fallback Local Offline (`VITE_USE_LOCAL_FALLBACK`)

Os serviços de `estudoDeCasoService.ts`, `peiService.ts` e `timelineService.ts` possuem suporte a mock local em `localStorage` para demonstrações offline:

- A variável de ambiente `VITE_USE_LOCAL_FALLBACK` controla esse comportamento (padrão: `false`).
- Quando a flag está desativada (`false`), qualquer erro do backend ou queda de rede é **imediatamente lançado como exceção** e exibido ao usuário como notificação de erro, garantindo fidelidade de integração.

---

### Gerenciamento de Estado

- **Estado Local de Telas:** Cada componente e formulário controla seu próprio estado interno via `useState` e referências com `useRef`, protegendo edições pendentes com `isDirty` + `<ConfirmModal />`.
- **Carregamento Sob Demanda e Estados Derivados (`App.tsx`):** O componente raiz `App.tsx` carrega os recursos do prontuário conforme a sub-rota ativa (`prontuario`, `estudo-de-caso`, `pei`, `pea`, `plano-acao`, `rai`) com cancelamento via `AbortController`, estados de erro explícitos por módulo e derivação sem estado duplicado (`estudoAtual` derivado de `estudosDoAluno[0] ?? null` e `atasPorId` via `useMemo`):
  - `alunoSelecionado`: Estudante atualmente em foco no prontuário.
  - `estudosDoAluno`, `peiAtual`, `peasDoAluno`, `planosAcaoDoAluno`, `raisDoAluno` e `atasDoAluno`: Dados carregados sob demanda do estudante em foco.
  - `timeline`: Lista de eventos cronológicos carregados da API.
  - `toasts`: Fila de notificações flutuantes ativas com limpeza de timers.
  - `modalAtivo`: Controle de exibição dos modais de ações rápidas (`'ATENDIMENTO' | 'ESTUDO' | 'EMITIR_RAE' | 'GERAR_DOSSIE' | 'ATA' | null`).

---

## 6. Formulários, Validações & Feedback Visual

### Padrão de Construção de Formulários

O projeto utiliza **componentes controlados nativos do React** sem dependência de bibliotecas externas como React Hook Form ou Formik:

```tsx
// Exemplo real de formulário controlado baseado em src/pages/FormularioEstudante.tsx
const [dados, setDados] = useState<DadosEstudanteFormulario>(() => obterEstadoInicial(estudante, tagsDisponiveis));
const [salvando, setSalvando] = useState(false);
const [erro, setErro] = useState('');

function alterarCampo(campo: keyof DadosEstudanteFormulario, valor: string) {
  setDados((prev) => ({ ...prev, [campo]: valor }));
}

async function submeter(evento: FormEvent<HTMLFormElement>) {
  evento.preventDefault();
  if (!dados.nomeCompleto.trim() || !dados.matricula.trim()) {
    setErro('Informe pelo menos o nome completo e a matrícula.');
    return;
  }
  setSalvando(true);
  try {
    await GestaoEstudantesService.salvar(dados);
    aoSalvar('Estudante salvo com sucesso!');
  } catch (falha: unknown) {
    setErro(falha instanceof Error ? falha.message : 'Falha ao salvar estudante.');
  } finally {
    setSalvando(false);
  }
}
```

- **Validação Síncrona:** Checagens obrigatórias de campos vazios (`.trim() === ''`) e integridade básica antes do disparo da requisição.
- **Validação do Back-end (RFC 9457):** Quando o Spring Boot rejeita a requisição com `400 Bad Request`, o objeto retornado contém o campo `errors: Record<string, string>`, que deve ser capturado e mapeado para os campos correspondentes ou renderizado em um alerta visual.

---

### Sistema de Notificações (Toasts)

O componente [`ToastAlert.tsx`](src/components/ToastAlert.tsx) exibe notificações flutuantes no canto inferior direito (`fixed bottom-5 right-5 z-50`):

- **Tipos de Toast:** `'sucesso'` (verde esmeralda), `'erro'` (vermelho) e `'alerta'` (âmbar).
- **Auto-dismiss:** Fechamento automático após 5 segundos (`setTimeout`).
- **Deduplicação de StrictMode:** O `App.tsx` utiliza `ultimosToastsRef = useRef<Map<string, number>>()` para impedir que o React 19 StrictMode em desenvolvimento renderize alertas duplicados em intervalo menor que 1 segundo.

```tsx
// Disparo padrão de Toast a partir de App.tsx:
adicionarToast(
  'sucesso',
  'Estudo de Caso Concluído!',
  `Estudo de Caso de ${alunoEmFoco.nome} finalizado e Linha do Tempo atualizada.`
);
```

---

### Sistema de Modais Acessíveis (`ModalBase.tsx` e `useModalBehavior.ts`)

Todos os modais do sistema devem utilizar `<ModalBase>` (ou, em modais customizados, o hook `useModalBehavior`) para garantir coerência visual e conformidade de acessibilidade:

- **Atributos de Acessibilidade:** `role="dialog"`, `aria-modal="true"`, `aria-labelledby={tituloId}` gerado via `useId()` (sem IDs duplicados ao empilhar modais).
- **Interação de Teclado (Pilha LIFO):** Pressionar `Escape` fecha apenas o modal do topo (a menos que `isLoading` seja verdadeiro) e restaura o foco ao elemento acionador ao fechar.
- **Bloqueio de Scroll com Contagem de Referências:** `useModalBehavior` gerencia `document.body.style.overflow = 'hidden'` por contagem de modais abertos, evitando que fechar um modal filho destrave o scroll do modal pai.
- **Backdrop:** Fundo escurecido com leve efeito de desfoque (`backdrop-blur-[1px] bg-black/50`).
- **Cabeçalho Gradiente:** Gradiente institucional IFPB (`from-ifpb-teal to-[#164e4b]`).

---

### Indicadores de Carregamento (*Loading States*)

Para manter o padrão de interface, utilize o spinner utilitário do Tailwind:

```tsx
<div className="flex items-center justify-center py-6">
  <div className="animate-spin rounded-full h-6 w-6 border-b-2 border-ifpb-teal"></div>
  <span className="ml-3 text-sm text-gray-600">Carregando dados...</span>
</div>
```

---

## 7. Guia Passo a Passo para Novas Features (Playbook do Agente)

Sempre que uma nova funcionalidade ou tela for solicitada ao Agente de IA, siga este checklist estrito em 7 etapas sequenciais:

```mermaid
flowchart TD
    Passo1["1. Criar Contratos TypeScript (src/types/<feature>.ts)"]
    Passo2["2. Implementar Serviço HTTP (src/services/<feature>Service.ts)"]
    Passo3["3. Criar Componentes e Modais (src/components/<Feature>.tsx)"]
    Passo4["4. Criar View/Página (src/pages/<Feature>.tsx - se aplicável)"]
    Passo5["5. Registrar Rota no App.tsx"]
    Passo6["6. Incluir Navegação no SidebarMenu.tsx"]
    Passo7["7. Validar com Oxlint e Compilação TypeScript"]

    Passo1 --> Passo2 --> Passo3 --> Passo4 --> Passo5 --> Passo6 --> Passo7
```

### Checklist Detalhado:

1. **Passo 1 — Criar Contratos e Tipos:**
   - Crie `src/types/<feature>.ts`.
   - Declare interfaces para `<Feature>RequestDTO`, `<Feature>ResponseDTO` e `<Feature>UpdateDTO` alinhadas aos DTOs do Spring Boot em `app/backend/src/main/java/com/br/CLAI/dto/`.
2. **Passo 2 — Implementar Camada de Serviço:**
   - Crie `src/services/<feature>Service.ts`.
   - Importe `apiFetch` de `./apiClient` e utilize `import type` para os DTOs.
   - Trate parâmetros de URL com `encodeURIComponent()` ou `URLSearchParams`.
3. **Passo 3 — Construir Componentes de UI:**
   - Crie componentes em `src/components/`.
   - Se a funcionalidade envolver modais, reutilize `<ModalBase>`.
   - Use classes do Tailwind com cores `ifpb-*` e ícones de `lucide-react`.
4. **Passo 4 — Construir a Página (quando aplicável):**
   - Se for uma tela principal de navegação, crie `src/pages/<Feature>.tsx`.
5. **Passo 5 — Registrar Rota:**
   - No arquivo `src/App.tsx`, adicione a nova rota dentro de `<Routes>`:
     ```tsx
     <Route path="/sua-rota" element={<SuaPagina />} />
     ```
6. **Passo 6 — Atualizar Navegação e Permissões:**
   - Se a tela tiver entrada no menu lateral, adicione o item em `src/components/SidebarMenu.tsx` respeitando as flags RBAC de `AuthContext.tsx` (e, se aplicável, a rota inicial em `src/utils/rotasPorCargo.ts`).
7. **Passo 7 — Validação e Build:**
   - Execute a verificação estática com `npm run lint` no diretório `app/frontend`.
   - Execute o build estrito com `npm run build` (`tsc -b && vite build`) para garantir que nenhuma regra de tipo ou `verbatimModuleSyntax` foi violada.

---

## 8. Comandos de Execução & Variáveis de Ambiente

### Scripts Disponíveis no `package.json`

Execute os comandos abaixo a partir da pasta `app/frontend`:

| Comando | O que faz no projeto |
| :--- | :--- |
| `npm run dev` | Inicia o servidor local do Vite na porta **5173** com HMR e proxy de `/api` apontado para o backend. |
| `npm run build` | Executa a checagem rigorosa de tipos TypeScript (`tsc -b`) e compila o bundle estático minificado em `dist/`. |
| `npm run lint` | Executa o linter ultrarrápido **Oxlint** validando regras de Hooks do React e boas práticas do TypeScript. |
| `npm run preview` | Sobe um servidor HTTP local simulando a execução dos arquivos estáticos compilados em `dist/`. |

> [!NOTE]
> **Sobre Testes Automatizados:** O comando `npm test` não está configurado no `package.json`. A suíte de testes unitários e de componentes deve ser padronizada futuramente com Vitest e React Testing Library.

---

### Variáveis de Ambiente ([`.env.example`](.env.example))

O front-end utiliza variáveis de ambiente com prefixo `VITE_` injetadas em tempo de build pelo Vite:

```dotenv
# URL base da API do Backend (padrão "/api" utiliza o proxy do Vite localmente
# ou o proxy reverso do Nginx quando executado via Docker Compose).
VITE_API_URL=/api

# Habilita o fallback em localStorage apenas quando o backend estiver
# indisponível (rede/503). Mantenha "false" em desenvolvimento integrado,
# homologação e produção: erros da API devem ser exibidos ao usuário.
VITE_USE_LOCAL_FALLBACK=false

# Alvo do proxy reverso de desenvolvimento no vite.config.ts (opcional, padrão http://localhost:8080)
# VITE_API_PROXY_TARGET=http://localhost:8080
```

---

### Execução via Docker (Produção & Homologação)

O front-end possui pipeline de build multi-stage definido em [`Dockerfile`](Dockerfile):

1. **Estágio 1 (`build`):** Imagem `node:22-alpine` que instala dependências (`npm ci`), recebe argumentos de build (`VITE_API_URL`, `VITE_USE_LOCAL_FALLBACK`) e compila a aplicação com `npm run build`.
2. **Estágio 2 (`runtime`):** Imagem leve `nginx:1.27-alpine` que copia os arquivos estáticos de `/app/dist` para `/usr/share/nginx/html`, processa as variáveis do `nginx.conf.template` via `envsubst` e expõe a porta `80`.

Para subir a aplicação completa (banco de dados, backend e frontend) com um único comando na raiz do projeto:

```bash
docker compose up -d --build
```

Acesse o front-end em: [http://localhost](http://localhost) (via Docker) ou [http://localhost:5173](http://localhost:5173) (via Vite local).
