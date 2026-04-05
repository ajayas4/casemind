# CaseMind — LLM Project Context Document

> This document is the single source of truth for the CaseMind project.
> Feed this to any LLM (Claude, GPT, Gemini) to get full project context before asking it to write code, design APIs, or make architectural decisions.

---

## 1. What Is CaseMind?

CaseMind is a **multi-tenant, AI-powered RAG (Retrieval-Augmented Generation) platform for law firms**.

Law firms (tenants) upload legal PDF documents (contracts, briefs, settlement terms) into cases. The system extracts, chunks, and embeds the content into a vector database. Lawyers can then ask natural language questions about their cases and receive AI-generated answers grounded in the actual documents.

**Business model:** B2B SaaS. Platform admin onboards law firms. Each firm manages their own users and cases independently. No firm can ever see another firm's data.

---

## 2. Tech Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Java | 17 |
| Framework | Spring Boot | 3.5.13 |
| AI Framework | Spring AI | 1.1.4 |
| LLM | OpenAI | GPT-4 (via API) |
| Embeddings | OpenAI | text-embedding-3-small (1536 dims) |
| Vector Store | Milvus | Latest |
| Relational DB | PostgreSQL | 15 |
| PDF Extraction | Apache PDFBox | 2.0.32 |
| Table Extraction | Tabula-java | 1.0.5 |
| Build | Maven | 3.x |
| Infrastructure | Docker Compose | - |

---

## 3. Architecture Overview

```
┌─────────────────────────────────────────────────────────┐
│                    REST API Layer                        │
│   DocumentController  TenantController  QueryController  │
│   CaseController      UserController                     │
└────────────────────────┬────────────────────────────────┘
                         │
              X-Tenant-ID header
              TenantInterceptor → TenantContext (ThreadLocal)
                         │
┌────────────────────────▼────────────────────────────────┐
│                   Service Layer                          │
│  PdfExtractionService   ChunkingService                  │
│  EmbeddingService       TenantService                    │
│  CaseService            QueryService                     │
└────────────┬────────────────────────┬───────────────────┘
             │                        │
┌────────────▼──────────┐  ┌─────────▼───────────────────┐
│     PostgreSQL         │  │          Milvus              │
│  (Relational metadata) │  │  (Vector embeddings)         │
│                        │  │                              │
│  tenants               │  │  Collection: casemind        │
│  users                 │  │  Partition key: tenant_id    │
│  cases                 │  │  Fields:                     │
│  documents             │  │    - id                      │
│  chunks ←──embedding_id┼──┼──→ embedding_id              │
└────────────────────────┘  │    - tenant_id (partition)   │
                             │    - case_id                 │
                             │    - content                 │
                             │    - embedding (float[1536]) │
                             └──────────────────────────────┘
```

---

## 4. Multi-Tenancy Design

### Strategy
**Milvus Partition Key per tenant.** A single Milvus collection (`casemind`) with `tenant_id` declared as the partition key. Milvus internally routes data into hash buckets, giving logical isolation per tenant with no 1024-partition ceiling.

### Roles
| Role | Description | tenant_id |
|---|---|---|
| `PLATFORM_ADMIN` | CaseMind super admin. Creates/suspends tenants. | NULL |
| `TENANT_ADMIN` | Law firm's designated admin. Manages users and cases within their firm. | Required |
| `TENANT_USER` | Lawyer or paralegal. Uploads docs, queries cases. | Required |

### Onboarding Flow (Hybrid Invite-based)
```
Platform admin → POST /admin/tenants
  └── Tenant created (status=PENDING)
  └── Milvus partition created: "tenant_{id}"
  └── Invite sent to admin_email

Firm admin clicks invite link → activates account (status=ACTIVE)
  └── Sets password
  └── Can now invite their own lawyers via POST /tenants/{id}/users
```

### Enforcement Rule
> Every DB query and every Milvus search MUST include `tenant_id` as a filter.
> The `TenantInterceptor` reads `X-Tenant-ID` from the HTTP header and stores it in `TenantContext` (ThreadLocal). Services read from `TenantContext`. No service method runs without a tenant context.

---

## 5. Database Schema (PostgreSQL)

### `tenants`
```sql
id              UUID PK
name            VARCHAR(255)          -- "Smith Law Firm"
slug            VARCHAR(100) UNIQUE   -- URL-safe identifier
admin_email     VARCHAR(255)          -- Primary contact
status          ENUM(PENDING, ACTIVE, SUSPENDED)
milvus_partition VARCHAR(100)         -- "tenant_<id>", created in Milvus on activation
created_at      TIMESTAMP
updated_at      TIMESTAMP
```

### `users`
```sql
id               UUID PK
tenant_id        UUID FK → tenants    -- NULL for PLATFORM_ADMIN
email            VARCHAR(255) UNIQUE
password_hash    VARCHAR(255)         -- NULL until invite accepted
full_name        VARCHAR(255)
role             ENUM(PLATFORM_ADMIN, TENANT_ADMIN, TENANT_USER)
status           ENUM(INVITED, ACTIVE, SUSPENDED)
invite_token     VARCHAR(255)         -- One-time token, cleared after use
invite_expires_at TIMESTAMP           -- 72-hour TTL
created_at       TIMESTAMP
updated_at       TIMESTAMP
```

### `cases`
```sql
id          UUID PK
tenant_id   UUID FK → tenants     -- Multi-tenancy guard
title       VARCHAR(500)          -- "Smith vs. Johnson 2026"
description TEXT
status      ENUM(OPEN, CLOSED, ARCHIVED)
created_by  UUID FK → users
created_at  TIMESTAMP
updated_at  TIMESTAMP
```

### `documents`
```sql
id                UUID PK
tenant_id         UUID FK → tenants    -- Multi-tenancy guard
case_id           UUID FK → cases
original_filename VARCHAR(500)
stored_path       VARCHAR(1000)        -- Local path (S3 key later)
file_size_bytes   BIGINT
status            ENUM(PENDING, PROCESSING, PROCESSED, FAILED)
error_message     TEXT                 -- Populated on FAILED
uploaded_by       UUID FK → users
created_at        TIMESTAMP
updated_at        TIMESTAMP
```

### `chunks`
```sql
id           UUID PK
tenant_id    UUID FK → tenants     -- Multi-tenancy guard + Milvus partition key
case_id      UUID FK → cases       -- For case-scoped RAG filtering
document_id  UUID FK → documents   -- Traceability back to source
content      TEXT                  -- Raw text of this chunk
chunk_type   ENUM(TEXT, TABLE)
page_number  INT
chunk_order  INT
embedding_id VARCHAR(255)          -- Milvus vector ID — join key between PG and Milvus
created_at   TIMESTAMP
```

---

## 6. Milvus Collection Schema

```
Collection name : casemind
Partition key   : tenant_id     ← Milvus routes data by this field
initialize-schema: true         ← Created at app startup

Fields:
  id           VARCHAR  (PK, auto)
  tenant_id    VARCHAR  (partition key)
  case_id      VARCHAR
  document_id  VARCHAR
  chunk_id     VARCHAR            ← matches chunks.id in PostgreSQL
  content      VARCHAR(65535)
  embedding    FLOAT_VECTOR[1536] ← OpenAI text-embedding-3-small
```

### Query pattern
```
1. Embed user's question → float[1536]
2. Search Milvus: filter = "tenant_id == '{tid}' && case_id == '{cid}'"
3. Returns top-K chunk_ids + content
4. Fetch chunk metadata from PostgreSQL WHERE id IN (chunk_ids)
5. Build prompt: question + chunk content → send to OpenAI
6. Return answer
```

---

## 7. Ingestion Pipeline

```
POST /documents/upload (multipart PDF)
  │
  ├─ 1. Save document record (status=PENDING)
  ├─ 2. Extract TEXT paragraphs (PDFBox 2.x)
  ├─ 3. Extract TABLE rows (Tabula-java)
  ├─ 4. Merge + sort elements by page/order
  ├─ 5. Chunk TEXT with overlap
  ├─ 6. Chunk TABLE row-based
  ├─ 7. For each chunk:
  │      - Embed via OpenAI (text-embedding-3-small)
  │      - Store in Milvus (partition: tenant_id)
  │      - Save chunk row in PostgreSQL (embedding_id = Milvus ID)
  └─ 8. Update document status → PROCESSED (or FAILED)
```

---

## 8. API Surface (Planned)

### Platform Admin
| Method | Path | Description |
|---|---|---|
| POST | `/admin/tenants` | Create a new tenant |
| GET | `/admin/tenants` | List all tenants |
| PATCH | `/admin/tenants/{id}/suspend` | Suspend a tenant |

### Tenant Management
| Method | Path | Description |
|---|---|---|
| POST | `/tenants/{id}/invite` | Invite a user to a tenant |
| GET | `/tenants/{id}/users` | List users in tenant |
| PATCH | `/tenants/{id}/users/{uid}/suspend` | Suspend a user |

### Cases
| Method | Path | Description |
|---|---|---|
| POST | `/cases` | Create a case (scoped to tenant) |
| GET | `/cases` | List cases (tenant-scoped, paginated) |
| GET | `/cases/{id}` | Get case details |

### Documents
| Method | Path | Description |
|---|---|---|
| POST | `/documents/upload` | Upload PDF (triggers ingestion) |
| GET | `/documents?caseId=` | List documents in a case |

### Query
| Method | Path | Description |
|---|---|---|
| POST | `/query` | Ask a question about a case |

### Debug
| Method | Path | Description |
|---|---|---|
| GET | `/chunks/{documentId}` | Inspect chunks for a document |

All non-admin endpoints require `X-Tenant-ID` header.

---

## 9. Key Architectural Decisions

| Decision | Choice | Reason |
|---|---|---|
| Vector store | Milvus | Production-grade, supports partition key for multi-tenancy |
| Multi-tenancy in Milvus | Partition Key on tenant_id | No 1024 limit, Milvus manages routing |
| PDF extraction | PDFBox 2.x + Tabula | PDFBox for text, Tabula for structured tables |
| Embedding model | text-embedding-3-small | Cost-efficient, 1536 dims, strong performance |
| Tenant onboarding | Hybrid invite-based | Platform controls access, firm self-manages users |
| DB isolation | tenant_id on every table | Enforced at interceptor + repository level |
| File storage | Local → S3 (later) | Start simple, swap path to S3 key |
| ddl-auto | update | Auto-manages schema in dev; use validate/none in prod |

---

## 10. Project Structure

```
src/main/java/com/ai/casemind/
├── CasemindApplication.java
├── config/
│   └── TenantInterceptor.java        (reads X-Tenant-ID → TenantContext)
├── context/
│   └── TenantContext.java            (ThreadLocal tenant holder)
├── controller/
│   ├── DocumentController.java
│   ├── TenantController.java
│   ├── CaseController.java
│   └── QueryController.java
├── model/
│   ├── Tenant.java                   (JPA entity)
│   ├── User.java                     (JPA entity)
│   ├── Case.java                     (JPA entity)
│   ├── Document.java                 (JPA entity)
│   ├── Chunk.java                    (JPA entity)
│   └── DocumentElement.java          (extraction DTO, not persisted)
├── repository/
│   ├── TenantRepository.java
│   ├── UserRepository.java
│   ├── CaseRepository.java
│   ├── DocumentRepository.java
│   └── ChunkRepository.java
└── service/
    ├── IngestionService.java          (interface)
    ├── PdfExtractionService.java      (implements IngestionService)
    ├── ChunkingService.java
    ├── EmbeddingService.java
    ├── TenantService.java
    ├── CaseService.java
    └── QueryService.java
```

---

## 11. Environment Variables

| Variable | Default | Description |
|---|---|---|
| `OPEN_AI_API_KEY` | — | OpenAI API key (required) |
| `DB_URL` | `jdbc:postgresql://localhost:5432/ragdb` | PostgreSQL URL |
| `DB_USERNAME` | `raguser` | PostgreSQL user |
| `DB_PASSWORD` | `ragpass` | PostgreSQL password |
| `MILVUS_HOST` | `localhost` | Milvus host |
| `MILVUS_PORT` | `19530` | Milvus gRPC port |

---

## 12. What's Built vs What's Planned

### ✅ Done
- PDF text extraction (PDFBox)
- PDF table extraction (Tabula)
- DocumentElement model
- PdfExtractionService (extract → merge → sort → store in vector DB)
- application.properties with Milvus + PostgreSQL config
- docker-compose (PostgreSQL + Milvus)
- Bruno API collection

### 🔲 In Progress / Next
- JPA entities (Tenant, User, Case, Document, Chunk)
- TenantContext + TenantInterceptor
- TenantService (create tenant + Milvus partition)
- CaseService
- ChunkingService (text with overlap + table row-based)
- QueryService (embed → Milvus search → LLM answer)
- Role-based access control
