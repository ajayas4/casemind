# CaseMind: AI-Powered Legal Document Intelligence

CaseMind is a production-ready **RAG (Retrieval-Augmented Generation)** platform designed for law firms. It securely ingests, extracts, and indexes complex PDF documents (text and tables), enabling high-precision legal querying with a full **RAGAS Evaluation** observability layer.

---

## 🚀 Key Features

- **Multi-Tenant Architecture**: Complete data isolation with 3-tier role-based access control (Super Admin, Tenant Admin, User).
- **RAG Evaluation Dashboard**: Real-time monitoring of pipeline quality using **RAGAS** metrics (Faithfulness, Relevancy, Precision).
- **Advanced Ingestion**: Structured extraction of both text and complex grid tables from legal PDFs.
- **Milvus Vector Store**: High-performance vector embeddings for instant retrieval across large case histories.
- **Premium UI**: Modern dark-themed dashboard for case management and quality reporting.

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| **Core** | Java 21 (LTS) |
| **Framework** | Spring Boot 3.4.3 |
| **Vector Store** | Milvus 2.4.x |
| **Relational DB** | PostgreSQL 15+ |
| **Eval Service** | Python (FastAPI + Ragas) |
| **LLM / Embeddings** | OpenAI (GPT-4o, text-embedding-3-small) |
| **Frontend** | React + Vite + Tailwind CSS |

---

## 🏗️ Architecture

```mermaid
graph TD
    UI[React Dashboard] -->|REST API| SB[Spring Boot Backend]
    SB -->|Metadata| PG[(PostgreSQL)]
    SB -->|Embeddings| MV[(Milvus Vector Store)]
    SB -->|Eval Request| FS[FastAPI Eval Service]
    FS -->|RAGAS Metrics| RAG[Ragas Framework]
    RAG -->|Calculated Scores| FS
    FS -->|JSON Response| SB
    SB -->|Persisted Results| UI
```

---

## 🔐 Security & Roles

CaseMind implements strict tenant-level isolation:

1.  **ROLE_PLATFORM_ADMIN (Super Admin)**:
    -   Universal observability of RAG performance across all tenants.
    -   Global tenant and system configuration management.
2.  **ROLE_TENANT_ADMIN**:
    -   Firm-level user management and case invitations.
    -   Tenant-specific document ingestion monitoring.
3.  **ROLE_TENANT_USER**:
    -   Document querying and analysis within assigned cases.

---

## 🏁 Getting Started

### 1. Prerequisites
- Docker & Docker Compose
- Java 21 (Microsoft/OpenJDK)
- Node.js 18+ (for Frontend)
- OpenAI API Key

### 2. Infrastructure Setup
```bash
# Start Milvus, Postgres, and the Evaluation Service
docker-compose up -d
```

### 3. Backend Setup
1.  Copy `.env.example` to `.env` and fill in your `OPENAI_API_KEY`.
2.  Run the application:
    ```bash
    ./mvnw spring-boot:run
    ```

### 4. Frontend Setup
```bash
cd frontend
npm install
npm run dev
```

The application will be available at **http://localhost:5173**.

---

## 📊 RAG Evaluation

CaseMind uses the **RAGAS (RAG Assessment)** framework to ensure reliability:
- **Faithfulness**: Detects hallucinations by verifying the answer against the retrieved context.
- **Answer Relevancy**: Measures how well the response addresses the user's specific query.
- **Context Precision**: Evaluates the quality of search results from Milvus.

> [!TIP]
> Access the **Evaluation Report** from the Super Admin dashboard to view historical performance trends and drill down into specific case failures.

---

## 📄 License
Private and Proprietary. Copyright © 2026.
