# SIGI / CLAI — Documentação Técnica do Back-end

API REST do **Sistema Integrado de Gestão Inclusiva (SIGI)** da **Coordenação Local de Acessibilidade e Inclusão (CLAI)** do IFPB.

- Código-fonte do back-end: [`app/backend`](.)
- Front-end (React/Vite): [`app/frontend`](../frontend/README.md)
- Execução completa via Docker (MongoDB + backend + frontend): [`DOCKER_GUIDE.md`](../../DOCKER_GUIDE.md)
- Inicialização de coleções, índices e seeds MongoDB: [`MongoIndexInitializer.java`](src/main/java/com/br/CLAI/config/MongoIndexInitializer.java), [`SistemaCatalogoBootstrapRunner.java`](src/main/java/com/br/CLAI/config/SistemaCatalogoBootstrapRunner.java) e [`DevSeedRunner.java`](src/main/java/com/br/CLAI/config/DevSeedRunner.java)

## Sumário

1. [Visão Geral do Projeto](#1-visão-geral-do-projeto-sigi--clai)
2. [Arquitetura e Comportamento do Sistema](#2-arquitetura-e-comportamento-do-sistema)
3. [Como Configurar e Executar o Projeto Localmente](#3-como-configurar-e-executar-o-projeto-localmente)
4. [Catálogo de Endpoints da API](#4-catálogo-de-endpoints-da-api)
5. [Tratamento de Erros e Exceções](#5-tratamento-de-erros-e-exceções-handler-e-exception)
6. [Como Testar a API no Postman](#6-como-testar-a-api-no-postman-collection)

---

## 1. Visão Geral do Projeto (SIGI / CLAI)

### Propósito da API

A API centraliza o acompanhamento pedagógico, clínico e administrativo de estudantes com necessidades específicas, expondo os seguintes módulos:

| Módulo | O que faz |
| :--- | :--- |
| **Gestão de Alunos (US 12)** | Cadastro de estudantes (com criação automática de `Acompanhamento`), filtros multicritério combinados (busca incremental acento-insensível via campos normalizados + regex no MongoDB, curso, turma, tag, ativo), atualização, inativação lógica (`INATIVO` / `EVADIDO`) e vínculo a tags de dificuldade. |
| **Catálogo de Indicadores** | Consulta do catálogo de tags/indicadores reutilizáveis ativos (`GET /api/indicadores`). |
| **Estudo de Caso e Plano de Ação (US 02)** | Registro do diagnóstico inicial, indicadores, versionamento (`v1 → v2`), **histórico familiar/socioemocional (dados sensíveis)** e **Plano de Ação da CLAI (Anexo II)** para estudos concluídos. |
| **Planejamento Pedagógico — PEI / PEA (US 03)** | **PEI** (Plano de Ensino Individualizado) e **PEA** (Plano de Ensino Adaptado, por componente curricular), com controle granular de acesso aos anexos do PEI pelo Coordenador. |
| **RAI / RAE e Notificações (US 03 / US 09)** | Relatório de Acompanhamento Individual (**RAI/RAE**) com habilidades desenvolvidas e notificação automática ao `COORDENADOR` quando há indicativo de regressão. |
| **Atendimentos** | Registro de atendimentos pedagógicos/psicológicos com janela de edição de **24 horas** restrita ao autor e omissão de atendimentos `PSICOLOGICO` para acesso funcional. |
| **Indicações / Demanda Espontânea (US 10)** | Indicação pedagógica de estudantes para triagem (`EM_TRIAGEM`), notificação automática à equipe CLAI e fluxo decisório de aprovação (iniciando Estudo de Caso em `RASCUNHO`) ou rejeição documentada. |
| **Atas de Reunião e Termos Aditivos (US 08)** | Registro de atas, compromissos com lembretes agendados, upload cifrado do documento físico assinado, assinaturas digitais com hash SHA-256 e emissão de Termos Aditivos em atas `FINALIZADA`. |
| **Prontuário Unificado e Timeline (US 09)** | Consolidado do estudante e linha do tempo cronológica unificada (Estudo de Caso, PEI, PEA, Atendimento, RAI/RAE e Ata) com filtragem RBAC/LGPD. |
| **Anexos do Estudante (US 11)** | Upload/download validado por *magic bytes* (`PDF`, `PNG`, `JPEG`); laudos e diagnósticos são **criptografados em repouso (AES-256-GCM)**, com liberação dinâmica de `LAUDO_MEDICO` pelo Coordenador. |
| **Dashboard de Alertas Pedagógicos & SUAP (US 05)** | Motor de análise de boletins SUAP (retenção/jubilamento e dissonância pedagógica), filtros por unidade/curso/turma/severidade e marcação de ciência/tratamento. |
| **Adaptação DUA via IA (US 07)** | Integração com a API Gemini para adaptação DUA de provas com minimização de dados (remoção de nome, matrícula e CPF) e verificação de preservação numérica. |
| **Auditoria Imutável e Dossiê Jurídico (US 06)** | Trilha `append-only` na coleção `audit_log` (com callbacks/listeners MongoDB bloqueando `UPDATE`/`DELETE` e repositório sem métodos de remoção), consulta paginada para `ADMIN` e exportação de Dossiê Jurídico (`INTERNO` / `EXTERNO`). |
| **Autenticação, RBAC, Usuários, Cargos e Vínculos (US 11)** | Login com JWT + *rate limiting* (`429`), autoridades sincronizadas com o banco em tempo real, revogação imediata de sessão, CRUD de usuários (`/api/usuarios`, `ADMIN`/`COORDENADOR`), gestão de cargos (`/api/cargos`) e vínculo estudante ↔ profissional (`/api/vinculos`). |

### Stack tecnológica

| Tecnologia | Versão / Detalhe |
| :--- | :--- |
| **Java** | 21 (`java.version`; imagem `eclipse-temurin:21`) |
| **Spring Boot** | 4.1.1 (`spring-boot-starter-parent`) |
| **Spring WebMVC** | `spring-boot-starter-webmvc` (CORS configurável por ambiente) |
| **Spring Security** | `spring-boot-starter-security` + `spring-boot-starter-security-oauth2-resource-server` (`STATELESS`, `@EnableMethodSecurity`) |
| **Spring AOP & Scheduling** | `spring-boot-starter-aspectj` (`AuditoriaAspect`) + `@Scheduled` (`AtaCompromissoLembreteService`) |
| **Spring Data MongoDB** | `spring-boot-starter-data-mongodb` (MongoDB Auditing, `SoftDeleteMongoRepositoryImpl`, `MongoTransactionManager`, `MongoTemplate`, Aggregation Pipeline, `UUID` BSON `standard`) |
| **Bootstrap & Índices MongoDB** | `MongoIndexInitializer` (18 coleções + 12 índices parciais únicos), `SistemaCatalogoBootstrapRunner` (cargos e tags oficiais), `DevSeedRunner` (seeds exclusivos de `dev`) e `AdminBootstrapRunner` |
| **Bean Validation** | `spring-boot-starter-validation` |
| **Actuator** | `spring-boot-starter-actuator` (health check do container) |
| **JWT** | Spring Security OAuth2 Resource Server + Nimbus JOSE/JWT (HS256 com chave ≥ 32 bytes) |
| **Senhas** | `BCryptPasswordEncoder` |
| **Banco de dados** | **MongoDB 7+** (`mongo:7` em Single-Node Replica Set `rs0` / **MongoDB Atlas**) + **Testcontainers MongoDB** (`mongo:7`) para testes de integração |
| **Build e Testes** | Maven (wrapper `mvnw` / `mvnw.cmd`), JUnit 5, Mockito, Testcontainers |
| **Erros** | RFC 9457 — `ProblemDetail` (`application/problem+json`) |

---

## 2. Arquitetura e Comportamento do Sistema

### Estrutura de pacotes (`com.br.CLAI`)

| Pacote | Papel |
| :--- | :--- |
| `config` | `MongoConfig`, `MongoIndexInitializer`, `SistemaCatalogoBootstrapRunner`, `DevSeedRunner`, `AdminBootstrapRunner`, `AuditoriaAspect`, `ClockConfig` e `IaClientConfig`. |
| `controller` | 22 controllers REST (`AuthController`, `UsuarioAdminController`, `AlunoController`, `IndicadorReutilizavelController`, `EstudoDeCasoController`, `PlanoAcaoController`, `ProntuarioController`, `PeiController`, `PeaController`, `AtendimentoController`, `RaiController`, `IndicacaoController`, `AtaReuniaoController`, `AnexoEstudanteController`, `TimelineController`, `NotificacaoController`, `AuditoriaController`, `DossieController`, `DashboardAlertaController`, `AdaptacaoDuaController`, `CargoController`, `VinculoEstudanteController`). |
| `domain` | 18 documentos MongoDB (`@Document`) herdando de `BaseEntity` (`deleted = false`) — exceto `AuditLog` (append-only imutável) — mais 4 subdocumentos embutidos (`RaiHabilidade` em `Rai`; `AtaAssinatura`, `AtaCompromisso` e `AtaTermoAditivo` em `AtaReuniao`) e enums em `domain.enums`. |
| `dto` | Contratos `dto.request` e `dto.response` com Bean Validation e `@JsonInclude(NON_NULL)`. |
| `exception` | `NaoEncontradoException`, `RegraDeNegocioException`, `AcessoNegadoException`, `ConflitoException`, `AtaFinalizadaException`, `IaTimeoutException`, `IaIndisponivelException`, `MuitasTentativasLoginException`, `ArmazenamentoException`. |
| `handler` | `GlobalExceptionHandler` (`@RestControllerAdvice`) → respostas `ProblemDetail` (RFC 9457). |
| `mapper` | Conversão Entidade ↔ DTO (`AlunoMapper`, `EstudoDeCasoMapper`, `PlanoAcaoMapper`, `PeaMapper`, `PeiMapper`, `AtendimentoMapper`, `IndicacaoMapper`). |
| `repository` | Repositórios Spring Data MongoDB estendendo `SoftDeleteMongoRepository` (em `repository.support`), consultas customizadas via `MongoTemplate`/Aggregation (`*RepositoryImpl`) e `AuditLogRepository` (`Repository` append-only sem métodos de deleção). |
| `security` | `SecurityConfig`, `JwtService`, `RbacGuard`, `LoginRateLimiter`, `AuditoriaFilter`, `UserDetailsServiceImpl`. |
| `service` | Regras de negócio, validação de vínculo (`AcessoEstudanteService`), criptografia (`CryptoStorageService`) e validação (`service.validator.EstudoDeCasoValidator`). |
| `util` | `ArquivoUploadUtils`, `BuscaTextualUtils`, `ListaTextoConverterUtils`. |

### Comportamentos padrão da API

#### 2.1 Autenticação, Rate Limiting e Autorização (RBAC)

1. `POST /api/auth/login` autentica com `username` e `senha` (BCrypt) e retorna o JWT (`LoginResponseDTO`).
   - **Proteção contra força bruta (`LoginRateLimiter`):** após **5 falhas consecutivas** na janela de **60 segundos** para o mesmo par IP + username, retorna **`429 Too Many Requests`** com header `Retry-After`.
2. Todas as demais rotas de negócio exigem `Authorization: Bearer <token>`.
3. O `JwtDecoder` valida assinatura HS256, expiração e consulta o usuário no banco (`sessionValidator`) verificando `acessoAtivo = true` e `tokenVersion`. As *authorities* são hidratadas diretamente do banco de dados a cada requisição (mudanças de cargo/revogação têm efeito imediato).
4. **Revogação imediata (TA11.4):** `PATCH /api/admin/usuarios/{id}/revogar-acesso` define `acessoAtivo = false` e incrementa `tokenVersion`. O administrador não pode revogar o próprio acesso. O CRUD em `/api/usuarios` aplica a mesma invalidação em `PATCH /{id}/status`, troca de senha e alteração de perfil/nível/autorização de saúde.
   - **Cadastro de usuários:** `ADMIN` e `COORDENADOR` criam/editam/ativam/excluem; o coordenador não pode criar `ADMIN`, conceder `SUPER_RESTRICAO` ou autorização de saúde, nem gerenciar administradores ou a si mesmo. O `username` é gerado automaticamente no formato `nome.cargo` na criação e permanece fixo após o cadastro. Usuários com `sistema = true` não podem ser desativados ou excluídos.
5. **Isolamento por Vínculo (`AcessoEstudanteService`):**
   - `ADMIN` e `COORDENADOR`: acesso amplo a todos os estudantes.
   - `PROFESSOR` e `ALUNO_APOIADOR`: acesso estrito apenas aos estudantes explicitamente vinculados pelo Coordenador em `/api/vinculos`.
   - `CLAI_PSICOPEDAGOGO`: acesso amplo quando não possui vínculos específicos; quando vinculado a 1+ estudantes, fica restrito apenas aos vinculados.

**Matriz RBAC resumida por módulo:**

| Recurso / Operação | `PROFESSOR` | `ALUNO_APOIADOR` | `CLAI_PSICOPEDAGOGO` | `COORDENADOR` | `ADMIN` |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Alunos (`POST`/`PUT`/`DELETE`)** | `403` | `403` | ✅ | ✅ | ✅ |
| **Estudo de Caso (`POST`/`PUT`/`PATCH`/`DELETE`)** | `403` | `403` | ✅ | ✅ | ✅ |
| **Plano de Ação (`POST`/`PUT`/`DELETE`)** | `403` | `403` | ✅ | ✅ | ✅ |
| **Atendimentos (`POST`/`PUT`)** | `403` | `403` | ✅ | ✅ | ✅ |
| **Atendimentos `PSICOLOGICO` (`GET` / Timeline)** | Omitido / `403` | Omitido / `403` | ✅ | ✅ | ✅ |
| **Atas de Reunião (`GET` e escrita)** | `403` | `403` | ✅ | ✅ | ✅ |
| **PEI (`GET`)** | ✅ (vinculados) | ✅ (vinculados) | ✅ | ✅ | ✅ |
| **PEI (`POST`/`PUT`/`DELETE`)** | `403` | `403` | ✅ | ✅ | ✅ |
| **Anexos do PEI (`/peis/{id}/anexos-sensiveis` e `/peas/pei/{peiId}`)** | `403` (salvo liberação do Coordenador) | `403` (salvo liberação do Coordenador) | ✅¹ | ✅ | ✅¹ |
| **Liberação de Anexos do PEI (`PUT /peis/{id}/permissoes-anexos`)** | `403` | `403` | `403` | ✅ | `403` |
| **PEA (`POST`/`PUT`/`DELETE`) e RAI (`POST`/`PUT`/`DELETE`)** | ✅ | `403` | ✅ | ✅ | ✅ |
| **Indicações (`POST` e `GET` por aluno/ID)** | ✅ | `403` | ✅ | ✅ | ✅ |
| **Aprovar / Rejeitar Indicações e Dashboard Alertas** | `403` | `403` | ✅ | ✅ | ✅ |
| **Exportar Dossiê Jurídico** | `403` | `403` | ✅ | ✅ | ✅ |
| **Vínculos (`/api/vinculos`) e Permissões de Laudos** | `403` | `403` | `403` | ✅ | `403` |
| **Cargos (`/api/cargos` escrita) e Usuários (`/api/usuarios`)** | `403` | `403` | `403` | ✅ | ✅ |
| **Auditoria (`/api/admin/auditoria`) e Revogação legada (`/api/admin/usuarios`)** | `403` | `403` | `403` | `403` | ✅ |

¹ Em `GET /api/peis/{id}/anexos-sensiveis`, o endpoint exige `COORDENADOR` por padrão ou perfil explicitamente liberado naquele PEI via `PUT /api/peis/{id}/permissoes-anexos`.

#### 2.2 Regras de Domínio Críticas

- **Estudo de Caso (`EstudoDeCasoService`):**
  - Estudos concluídos (`ATIVO` ou `ENCERRADO`) têm conteúdo **estritamente imutável** (`PUT` retorna `400`).
  - `PATCH /api/estudos-de-caso/{id}/reabrir` **preserva o estudo concluído intacto** e cria uma **nova versão em `RASCUNHO`** (`versao + 1`, `estudoOrigem` apontando para a raiz).
  - `DELETE /api/estudos-de-caso/{id}` permite exclusão lógica (`deleted = true` via `SoftDeleteMongoRepositoryImpl`) tanto de estudos em `RASCUNHO` quanto **concluídos (`ATIVO`/`ENCERRADO`)**, desfazendo previamente referências de `Indicacao.estudoDeCaso` e `EstudoDeCaso.estudoOrigem` para manter integridade referencial.
- **Atas de Reunião (`AtaReuniaoService`):**
  - Editar uma ata em `RASCUNHO` alterando seu hash normativo SHA-256 invalida automaticamente assinaturas anteriores obsoletas, permitindo nova coleta e finalização sem deadlock.
  - Atas `FINALIZADA` são imutáveis (`409 Conflict`), aceitando apenas **Termos Aditivos** (`POST /api/atas/{id}/termos-aditivos`) e conclusão de compromissos.
- **Anexos e Storage Cifrado (`AnexoEstudanteService`, `CryptoStorageService`):**
  - Validação obrigatória de **MIME + magic bytes** (`%PDF-`, PNG, JPEG) e sanitização de nome de arquivo.
  - Limpeza automática do arquivo físico no volume em caso de *rollback* transacional ou substituição de documento assinado de ata.
  - `LAUDO_MEDICO`: acesso padrão restrito ao `COORDENADOR`, com liberação/revogação dinâmica por cargo via `PUT /api/anexos/{anexoId}/permissoes-acesso`. `DIAGNOSTICO_NEUROPSICOLOGICO`: exclusivo `COORDENADOR`. `PROFESSOR` não pode realizar upload de anexos sensíveis (`403`).

---

## 3. Como Configurar e Executar o Projeto Localmente

### Pré-requisitos

- **JDK 21**
- **Docker + Docker Compose** (necessário para o MongoDB 7 local em Replica Set e para os testes `@MongoIntegrationTest` via Testcontainers) **ou** cluster **MongoDB Atlas**
- Maven (ou wrapper `mvnw` / `mvnw.cmd` em `app/backend`)

### Variáveis de ambiente principais

| Variável | Padrão (`dev`) | Uso |
| :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | `dev` | Perfil ativo (`dev` ou `prd`) |
| `SPRING_MONGODB_URI` | `mongodb://sigi:sigi@localhost:27017/sigi_clai?authSource=admin&replicaSet=rs0` | URI completa do MongoDB (obrigatória em `prd`; aceita MongoDB Atlas `mongodb+srv://...` ou container local) |
| `MONGO_USER` / `MONGO_PASSWORD` / `MONGO_DB` / `MONGO_PORT` | `sigi` / `sigi` / `sigi_clai` / `27017` | Componentes da URI padrão em `dev` e credenciais do container Docker |
| `JWT_SECRET` | chave dev (≥ 32 bytes) | Chave HMAC-SHA256 do JWT (obrigatória em `prd`, ≥ 32 bytes) |
| `AES_KEY` | chave dev 32 bytes | Chave AES-256-GCM para anexos sensíveis (obrigatória em `prd`) |
| `ATTACHMENTS_STORAGE_PATH` | `/app/storage/anexos` | Diretório físico dos anexos cifrados/pedagógicos |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Origens permitidas no CORS |
| `GEMINI_API_KEY` / `GEMINI_MODEL` | `""` / `gemini-3.5-flash-lite` | Chave e modelo da API Gemini (DUA) |

### Inicialização Automática do MongoDB (Substitui o Flyway)

Executada de forma idempotente no startup da aplicação na seguinte ordem:
1. **`MongoIndexInitializer` (`@Order(1)`, todos os perfis):** garante a criação das **18 coleções**, dos **12 índices únicos parciais** (`deleted: false` / `tratado: false` / `status: ATIVO|RASCUNHO`) e de todos os índices de consulta/ordenação.
2. **`SistemaCatalogoBootstrapRunner` (`@Order(2)`, todos os perfis):** provisiona os 5 cargos estruturais RBAC (`sistema = true`) e as 5 tags oficiais de deficiência (`IndicadorReutilizavel`).
3. **`DevSeedRunner` (`@Order(5)`, apenas `@Profile("dev")`):** semeia usuários de teste (`senha123`), alunos, acompanhamentos e vínculos com UUIDs fixos para uso local e coleções Postman.
4. **`AdminBootstrapRunner` (`@Order(10)`):** garante de forma *fail-fast* o provisionamento do administrador inicial em `prd` caso não exista nenhum usuário `ADMIN`.

### Execução de testes e aplicação

> Os testes de integração (`@MongoIntegrationTest`) utilizam um container singleton `mongo:7` do **Testcontainers** (Replica Set nativo) — certifique-se de que o Docker Desktop esteja ativo ao executar `mvnw test`.

```powershell
cd app/backend
.\mvnw.cmd clean test -B
.\mvnw.cmd spring-boot:run
```

- API: `http://localhost:8080`
- Health check: `GET http://localhost:8080/actuator/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Limite de upload configurado em `application.yaml`: **10 MB por arquivo/requisição**.

---

## 4. Catálogo de Endpoints da API

- Todas as rotas exigem `Authorization: Bearer <token>`, exceto `POST /api/auth/login`, `/actuator/**`, `/swagger-ui/**` e `/v3/api-docs/**`.

| Módulo | Base Route | Principais Rotas |
| :--- | :--- | :--- |
| **Auth** | `/api/auth` | `POST /login` (pública, rate-limit `429`), `GET /me` |
| **Usuários** | `/api/usuarios` | `GET /`, `GET /{id}`, `POST /`, `PUT /{id}`, `PATCH /{id}/status`, `DELETE /{id}` (leitura e escrita: `ADMIN` e `COORDENADOR`; coordenador não cria `ADMIN` nem concede `SUPER_RESTRICAO`/autorização de saúde) |
| **Admin Usuários (legado)** | `/api/admin/usuarios` | `GET /`, `PATCH /{id}/revogar-acesso` (`ADMIN`) |
| **Admin Auditoria** | `/api/admin/auditoria` | `GET /` (paginado/filtrado no banco, `ADMIN`) |
| **Alunos** | `/api/alunos` | `GET /`, `GET /{id}`, `GET /{id}/acompanhamento`, `POST /`, `PUT /{id}`, `DELETE /{id}` |
| **Prontuário & Timeline** | `/api/alunos` | `GET /{estudanteId}/prontuario`, `GET /{estudanteId}/historico-socioemocional`, `GET /{alunoId}/timeline` |
| **Dossiê Jurídico** | `/api/alunos` | `GET /{id}/dossie/exportar?escopo=INTERNO\|EXTERNO` |
| **Anexos** | `/api` | `POST /alunos/{id}/anexos`, `GET /alunos/{id}/anexos`, `GET /alunos/{id}/laudos-medicos`, `PUT /anexos/{anexoId}/permissoes-acesso`, `GET /anexos/{anexoId}/download` |
| **Indicadores** | `/api/indicadores` | `GET /` (`List<IndicadorRespostaDTO>`) |
| **Estudo de Caso** | `/api/estudos-de-caso` | `GET /{id}`, `GET /aluno/{alunoId}`, `POST /`, `PUT /{id}`, `PATCH /{id}/reabrir`, `DELETE /{id}` |
| **Plano de Ação** | `/api/planos-acao` | `GET /`, `GET /{id}`, `GET /acompanhamento/{id}`, `GET /aluno/{alunoId}`, `POST /`, `PUT /{id}`, `DELETE /{id}` |
| **PEI** | `/api/peis` | `GET /`, `GET /{id}`, `GET /acompanhamento/{id}`, `GET /aluno/{alunoId}`, `GET /{id}/anexos-sensiveis`, `PUT /{id}/permissoes-anexos`, `POST /`, `PUT /{id}`, `DELETE /{id}` |
| **PEA** | `/api/peas` | `GET /`, `GET /{id}`, `GET /acompanhamento/{id}`, `GET /aluno/{alunoId}`, `GET /pei/{peiId}`, `POST /`, `PUT /{id}`, `DELETE /{id}` |
| **Atendimentos** | `/api/atendimentos` | `POST /`, `GET /{id}`, `GET /aluno/{alunoId}`, `PUT /{id}` (24h autor) |
| **RAI / RAE** | `/api/rais` | `POST /`, `PUT /{id}`, `DELETE /{id}`, `GET /{id}`, `GET /aluno/{alunoId}` |
| **Indicações** | `/api/indicacoes` | `POST /`, `PATCH /{id}/aprovar`, `PATCH /{id}/rejeitar`, `GET /`, `GET /{id}`, `GET /aluno/{alunoId}` |
| **Atas de Reunião** | `/api/atas` | `POST /`, `GET /{id}`, `GET /aluno/{alunoId}`, `PUT /{id}`, `POST /{id}/documento-assinado`, `GET /{id}/documento-assinado`, `POST /{id}/assinaturas`, `POST /{id}/finalizar`, `POST /{id}/termos-aditivos`, `GET /{id}/termos-aditivos`, `PATCH /{id}/compromissos/{compromissoId}/concluir` |
| **Notificações** | `/api/notificacoes` | `POST /`, `GET /?perfil=...`, `GET /minhas`, `PATCH /{id}/ler` |
| **Dashboard Alertas** | `/api/dashboard/alertas` | `GET /`, `GET /{id}`, `PATCH /{id}/tratar`, `POST /analisar`, `POST /analisar/{alunoId}` |
| **Adaptação DUA (IA)** | `/api/dua` | `POST /adaptar` |
| **Cargos** | `/api/cargos` | `GET /`, `GET /{id}`, `POST /`, `PUT /{id}`, `PATCH /{id}/status`, `DELETE /{id}` |
| **Vínculos** | `/api/vinculos` | `GET /profissionais`, `GET /`, `GET /profissionais/{usuarioId}`, `GET /estudantes/{alunoId}`, `POST /`, `PUT /profissionais/{usuarioId}/estudantes`, `DELETE /{id}` |

---

## 5. Tratamento de Erros e Exceções (`handler` e `exception`)

O [`GlobalExceptionHandler`](src/main/java/com/br/CLAI/handler/GlobalExceptionHandler.java) padroniza todas as falhas em **RFC 9457 `ProblemDetail`** (`application/problem+json`) com `type`, `title`, `status`, `detail` e `timestamp`:

| Exceção | Status HTTP | Cenário |
| :--- | :---: | :--- |
| `NaoEncontradoException` | **404** | Recurso ou arquivo físico no volume não encontrado. |
| `ConflitoException` / `DataIntegrityViolationException` / `AtaFinalizadaException` | **409** | Matrícula/código/vínculo duplicado, cargo em uso, violação de integridade no banco ou alteração de ata `FINALIZADA`. |
| `RegraDeNegocioException` / `MethodArgumentNotValidException` / `HttpMessageNotReadableException` / `MethodArgumentTypeMismatchException` / `MissingServletRequestParameterException` / `ConstraintViolationException` | **400** | Regras de domínio, validação Bean Validation, JSON malformado, UUID/parâmetros inválidos ou upload com assinatura/MIME inválido. |
| `AcessoNegadoException` / `AccessDeniedException` | **403** | Violação de RBAC, acesso a estudante sem vínculo ou tentativa de *Path Traversal*. |
| `AuthenticationException` / `DisabledException` / `LockedException` | **401** | Credenciais inválidas, JWT ausente/expirado ou sessão revogada. |
| `MuitasTentativasLoginException` | **429** | Excesso de tentativas inválidas de login (inclui header `Retry-After`). |
| `MaxUploadSizeExceededException` | **413** | Arquivo enviado acima do limite configurado (10 MB). |
| `IaTimeoutException` / `IaIndisponivelException` | **504** / **503** | Timeout ou indisponibilidade na integração com a API Gemini. |
| `ArmazenamentoException` / `SecurityException` (cripto) / `Exception` | **500** | Falhas internas de I/O, criptografia ou erros inesperados (sem vazar *stacktrace*). |

---

## 6. Como Testar a API no Postman (`collection/`)

As coleções Postman v2.1 permanecem em [`app/backend/collection/`](collection) (`US02`, `US03`, `US11`). No perfil `dev`, o `DevSeedRunner` semeia automaticamente no MongoDB os usuários base (`senha123`): `administrador.do.sistema.admin`, `coordenador.geral.clai.coordenador`, `psicopedagoga.medica.especialista.clai_psicopedagogo`, `professor.titular.professor` e `aluno.apoiador.teste.aluno_apoiador`.

> [!NOTE]
> Para as coleções `US02` e `US03`, realize antes `POST /api/auth/login` e configure o `Bearer Token` no Postman (o header legado `X-User-Id` é ignorado pelo back-end).

---

## Licença

Projeto acadêmico e institucional vinculado ao **Instituto Federal de Educação, Ciência e Tecnologia da Paraíba (IFPB)**.
