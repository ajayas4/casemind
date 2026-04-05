# CaseMind

CaseMind is a Spring Boot-based **RAG (Retrieval-Augmented Generation)** application that ingests PDF documents, extracts structured content (text and tables), stores it in PostgreSQL, and leverages ChromaDB as a vector store with OpenAI for AI-powered document retrieval and querying.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.5.13 |
| AI Framework | Spring AI 1.1.4 |
| LLM | OpenAI |
| Vector Store | ChromaDB 0.5.0 |
| Relational DB | PostgreSQL 15 |
| PDF Processing | Apache PDFBox 3.0.2 |
| Build Tool | Maven |
| Containerization | Docker Compose |

---

## Architecture Overview

```
PDF Upload (REST API)
        │
        ▼
PdfExtractionService
  ├── extractText()   → paragraphs as DocumentElements
  └── extractTables() → rows/cells as DocumentElements
        │
        ▼
DocumentElement (type, content, page, order)
        │
        ├──▶ PostgreSQL  (persistent storage)
        └──▶ ChromaDB    (vector embeddings → OpenAI RAG)
```

---

## Project Structure

```
casemind/
├── src/
│   └── main/
│       ├── java/com/ai/casemind/
│       │   ├── CasemindApplication.java       # Entry point
│       │   ├── controller/
│       │   │   └── DocumentController.java    # REST endpoints
│       │   ├── model/
│       │   │   └── DocumentElement.java       # Extracted content model
│       │   └── service/
│       │       ├── IngestionService.java      # Ingestion interface
│       │       └── PdfExtractionService.java  # PDF extraction logic
│       └── resources/
│           └── application.properties
├── docker-compose.yml
├── pom.xml
└── .env                                       # Local env variables (not committed)
```

---

## Prerequisites

- Java 17+
- Maven 3.8+
- Docker & Docker Compose
- An OpenAI API key

---

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/your-org/casemind.git
cd casemind
```

### 2. Configure environment variables

Copy the `.env` file and fill in your OpenAI API key:

```bash
cp .env .env.local
```

The `.env` file contains:

```env
# OpenAI
OPEN_AI_API_KEY=your-openai-api-key-here

# PostgreSQL
DB_URL=jdbc:postgresql://localhost:5432/ragdb
DB_USERNAME=raguser
DB_PASSWORD=ragpass

# ChromaDB
CHROMA_HOST=http://localhost
CHROMA_PORT=8000
```

> **Note:** The `.env` file is gitignored. Never commit credentials to version control.

### 3. Start infrastructure with Docker Compose

```bash
docker-compose up -d
```

This starts:
- **PostgreSQL** on port `5432` (DB: `ragdb`, User: `raguser`)
- **ChromaDB** on port `8000` with persistent storage

### 4. Run the application

Export environment variables and run:

```bash
export $(cat .env | xargs)
./mvnw spring-boot:run
```

Or if using IntelliJ IDEA, install the **EnvFile plugin** and point it to your `.env` file in the run configuration.

The app starts on **http://localhost:8080**.

---

## API Reference

### Upload a PDF document

```
POST /api/documents/upload
Content-Type: multipart/form-data
```

**Request:**

| Field | Type | Description |
|---|---|---|
| `file` | `MultipartFile` | The PDF file to ingest |

**Example (curl):**

```bash
curl -X POST http://localhost:8080/api/documents/upload \
  -F "file=@/path/to/document.pdf"
```

---

## Data Model

### `DocumentElement`

Represents a single extracted unit from a PDF.

| Field | Type | Description |
|---|---|---|
| `type` | `Enum` | `TEXT`, `TABLE`, or `IMAGE` |
| `content` | `String` | Extracted content |
| `page` | `int` | Page number in the source PDF |
| `order` | `int` | Sequential order within the document |

---

## Configuration Reference

All configuration is in `src/main/resources/application.properties` and driven by environment variables:

```properties
# OpenAI
spring.ai.openai.api-key=${OPEN_AI_API_KEY}

# PostgreSQL
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=org.postgresql.Driver

# JPA
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

# ChromaDB
spring.ai.vectorstore.chroma.client.host=${CHROMA_HOST}
spring.ai.vectorstore.chroma.client.port=${CHROMA_PORT}
```

> `ddl-auto=update` automatically manages schema changes. Set to `validate` or `none` in production.

---

## Running Tests

```bash
./mvnw test
```

---

## Docker Services

| Service | Image | Port | Purpose |
|---|---|---|---|
| `postgres-db` | `postgres:15` | `5432` | Relational database |
| `chromadb` | `chromadb/chroma:0.5.0` | `8000` | Vector store for embeddings |

To stop and remove containers:

```bash
docker-compose down
```

To also remove persistent volumes:

```bash
docker-compose down -v
```

---

## License

This project is private and proprietary. All rights reserved.
