# 🐳 Guia de Execução com Docker — SIGI / CLAI (MongoDB)

Este documento orienta a equipe de desenvolvimento e QA sobre como executar, testar e administrar o ambiente completo do **Sistema Integrado de Gestão Inclusiva (SIGI / CLAI)** utilizando Docker e Docker Compose com **MongoDB 7 (Replica Set `rs0`)** ou **MongoDB Atlas**.

---

## 🏗️ 1. Arquitetura dos Containers

A stack é composta por 3 serviços orquestrados na rede interna isolada `sigi-network`:

```mermaid
flowchart TD
    subgraph Host["Máquina Host (Desenvolvedor / QA)"]
        Browser["Navegador Web\n(http://localhost:5173)"]
        ClientDB["MongoDB Compass / mongosh\n(localhost:27017)"]
        CurlAPI["Requisições HTTP / Postman\n(http://localhost:8080)"]
    end

    subgraph Docker["Ambiente Docker (sigi-network)"]
        subgraph FrontC["Container sigi-frontend (Nginx 1.27 Alpine)"]
            SPA["React 19 SPA"]
            Proxy["Proxy Reverso (/api/ -> backend:8080)"]
        end

        subgraph BackC["Container sigi-backend (JRE 21 Alpine)"]
            Spring["Spring Boot 4.1.1 API REST\n(Porta 8080)"]
            Bootstrap["MongoIndexInitializer + Catálogo Sistema\n(+ DevSeedRunner em DEV)"]
            Actuator["Healthcheck (/actuator/health)"]
        end

        subgraph DbC["Container sigi-db (MongoDB 7 - Replica Set rs0)"]
            Mongo["MongoDB Server\nDatabase: sigi_clai\n18 coleções + índices parciais únicos"]
        end

        VolMongo[("Volume Nomeado:\nsigi_mongo_data")]
        VolAttach[("Volume Nomeado:\nsigi_attachments_data\n(/app/storage/anexos - US 11)")]
    end

    Browser -->|Porta 5173:80| FrontC
    Proxy -->|Rede Interna: http://backend:8080| BackC
    CurlAPI -->|Porta 8080:8080| BackC
    ClientDB -->|Porta 27017:27017| DbC
    BackC -->|Rede Interna: mongodb://db:27017/sigi_clai?replicaSet=rs0| DbC

    DbC --- VolMongo
    BackC --- VolAttach
```

### 📋 Mapeamento de Portas e Volumes

| Serviço | Container | Imagem Base | Porta Host | Porta Container | Volume / Finalidade |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **`db`** | `sigi-db` | `mongo:7` | `27017` | `27017` | `sigi_mongo_data` (persistência das coleções e índices) |
| **`backend`** | `sigi-backend` | `eclipse-temurin:21-jre-alpine` | `8080` | `8080` | `sigi_attachments_data` (armazenamento de anexos cifrados da US 11 em `/app/storage/anexos`) |
| **`frontend`** | `sigi-frontend` | `nginx:1.27-alpine` | `5173` | `80` | Servir SPA React compilado e proxy reverso para API |

---

## 🚀 2. Passo a Passo de Inicialização

### Pré-requisitos
* **Docker Desktop** (Windows / macOS) ou **Docker Engine + Docker Compose v2** (Linux) instalado e em execução.
* Portas `5173`, `8080` e `27017` livres na sua máquina host (ou configuradas no arquivo `.env`).

### Passo 1 — Criar o arquivo `.env` a partir do modelo
* **Windows (PowerShell):**
  ```powershell
  Copy-Item .env.example .env
  ```
* **Linux / macOS (Bash):**
  ```bash
  cp .env.example .env
  ```

### Passo 2 — Subir a aplicação conforme o ambiente desejado

#### 💻 Ambiente de Desenvolvimento (`dev`)
Sobe o MongoDB 7 em modo Single-Node Replica Set (`rs0`) para suportar transações ACID (`@Transactional`), executa `MongoIndexInitializer`, `SistemaCatalogoBootstrapRunner` e `DevSeedRunner`:

```bash
docker compose -f docker-compose.dev.yml up -d --build
# ou (retrocompatível):
docker compose up -d --build
```

#### 🔒 Ambiente de Produção (`prd`)
Suporta dois modos de operação:

1. **Com MongoDB Atlas (Recomendado para Cloud / Render):**
   Defina `SPRING_MONGODB_URI=mongodb+srv://...` no `.env.prd` e suba apenas backend + frontend:
   ```powershell
   Copy-Item .env.prd.example .env.prd
   docker compose --env-file .env.prd -f docker-compose.prd.yml up -d --build
   ```
2. **Com MongoDB self-hosted em VPS (`--profile local-db`):**
   Defina `SPRING_MONGODB_URI=mongodb://<user>:<password>@db:27017/sigi_clai?authSource=admin&replicaSet=rs0`, `MONGO_USER`, `MONGO_PASSWORD`, `MONGO_DB` e `MONGO_REPLICA_SET_KEY` no `.env.prd`:
   ```powershell
   docker compose --env-file .env.prd -f docker-compose.prd.yml --profile local-db up -d --build
   ```

> [!IMPORTANT]
> - **Spring Boot 4.1.1:** a variável de conexão é `SPRING_MONGODB_URI` (`spring.mongodb.uri`).
> - **Primeiro acesso (`ADMIN`):** em `prd` não há seeds de usuários; configure `BOOTSTRAP_ADMIN_USERNAME` e `BOOTSTRAP_ADMIN_PASSWORD` no `.env.prd`.
> - **Backup crítico:** faça backup periódico do volume `sigi_mongo_prd_data` (ou snapshots no Atlas) e do volume `sigi_attachments_prd_data` **junto com a `AES_KEY`**.

---

## 🗄️ 3. Como Conectar ao Banco de Dados (MongoDB Compass / `mongosh`)

### String de Conexão (DEV)
```text
mongodb://sigi:sigi@localhost:27017/sigi_clai?authSource=admin&directConnection=true
```
> Use `directConnection=true` ao conectar do host local via Compass/DataGrip, pois o Replica Set anuncia o hostname interno `db:27017`.

### Acessar via `mongosh` no container
```bash
docker exec -it sigi-db-dev mongosh -u sigi -p sigi --authenticationDatabase admin sigi_clai
```

Exemplos úteis:
```javascript
show collections
db.aluno.find({ deleted: false }, { nome: 1, matricula: 1 })
db.usuario.getIndexes()
```

---

## 🧪 4. Testes Automatizados (Testcontainers MongoDB)

Os testes de integração (`@MongoIntegrationTest`) utilizam **Testcontainers** com `mongo:7` (Replica Set nativo). Certifique-se de que o **Docker Desktop** esteja em execução e rode:

```powershell
cd app/backend
./mvnw clean test
```
