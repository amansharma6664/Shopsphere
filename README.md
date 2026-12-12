# ShopSphere - AI-powered e-commerce (Spring Boot + React + MySQL)

A complete online store with an **AI shopping assistant** built on **RAG** (Retrieval-Augmented Generation).
No Docker, no extra servers: you only need Java, Node.js and MySQL.

## Features

- Product catalogue with categories, keyword search and **AI smart search** (search by meaning, e.g. "something for a rainy commute")
- Registration / login (JWT), cart, checkout and order history (payments are demo-only)
- **Chatbot "Sphere"**
  - answers from company PDFs (returns, shipping, warranty, FAQ ...) using RAG
  - recommends products from the live catalogue (prices and stock are always current)
  - knows the logged-in customer's recent orders ("Where is my order?")
  - understands English, Hindi and Hinglish
- "You may also like" suggestions powered by embeddings
- Admin page to upload new PDFs into the chatbot's knowledge base
- Works **without an API key** (offline mode with local embeddings), so you can try it immediately

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 17+, Spring Boot 3.5, Spring Security (JWT), Spring Data JPA |
| Database | MySQL 8+ (relational data **and** embedding vectors) |
| AI | OpenAI API (chat + embeddings) or any OpenAI-compatible provider |
| RAG | Apache PDFBox for PDF text, chunking, in-memory vector index backed by MySQL |
| Frontend | React 18, Vite, React Router, plain CSS |

## Folder structure

```
shopsphere/
├── README.md
├── backend/                         Spring Boot API
│   ├── pom.xml
│   ├── .env.example                 optional settings template
│   └── src/main/
│       ├── java/com/shopsphere/
│       │   ├── config/              security, CORS, typed properties, SPA forwarding
│       │   ├── security/            JWT service + filter
│       │   ├── user/                accounts, login, register
│       │   ├── product/             catalogue + semantic search endpoint
│       │   ├── order/               checkout and order history
│       │   ├── ai/                  OpenAI client, embeddings, vector store, PDF ingestion, chat (RAG)
│       │   ├── bootstrap/           first-start seeding and AI indexing, health endpoint
│       │   └── common/              error handling, helpers
│       └── resources/
│           ├── application.properties
│           └── knowledge/           the company PDFs the chatbot learns from
├── frontend/                        React app (Vite)
│   └── src/ (pages, components, context, api.js, styles.css)
├── scripts/
│   ├── generate_knowledge_pdfs.py   regenerates the sample PDFs
│   ├── generate_product_images.py   redraws the product illustrations (frontend/public/products)
│   └── build-fullstack.sh / .bat    builds one JAR that serves API + website
└── docs/ARCHITECTURE.md
```

## Quick start (local)

Prerequisites: **JDK 17+**, **Maven 3.9+**, **Node.js 18+**, **MySQL 8+ running on localhost:3306**.

By default the backend connects as user `root` with password `root`. If yours differs, create `backend/.env`
(copy `backend/.env.example`) and set `DB_USERNAME` / `DB_PASSWORD`. The database `shopsphere` and all tables are created automatically.

**Terminal 1 - backend**

```bash
cd backend
mvn spring-boot:run
```

**Terminal 2 - frontend**

```bash
cd frontend
npm install        # first time only
npm run dev
```

Open **http://localhost:5173**.

> **Shortcut:** a ready-built copy of the website is already bundled inside the backend. With only the backend running
> you can open **http://localhost:8080** and use the whole shop, without Node.js at all. The backend runs on http://localhost:8080 (health check: `/api/health`).

On the first start the backend creates demo products, the admin account and indexes the PDFs.

| Role | Email | Password |
|---|---|---|
| Admin | `admin@shopsphere.com` | `Admin@123` |

Customers can simply sign up from the website.

## Turning on full AI (optional)

Create `backend/.env` and add your key:

```
OPENAI_API_KEY=sk-...
```

Restart the backend (if the key is invalid or has no credit, the app falls back to offline mode automatically). It re-embeds everything with OpenAI automatically and Sphere starts giving natural-language answers.
You can also set the key as a normal environment variable. Without a key the chatbot still works, but shows the best matching passage instead of a written answer.

Other providers: any OpenAI-compatible API works. Example for Groq-style endpoints:

```
OPENAI_BASE_URL=https://api.groq.com/openai/v1
OPENAI_CHAT_MODEL=llama-3.1-8b-instant
```
(The embeddings endpoint must be supported by the provider too; otherwise leave `OPENAI_API_KEY` unset and use offline embeddings.)

## How the AI / RAG works

1. **Indexing (at startup)** - every PDF in `backend/src/main/resources/knowledge/` is read with PDFBox, split into ~900-character chunks, embedded and saved in the `knowledge_chunks` table. Products are embedded too. Unchanged files are skipped (SHA-256 hash), so restarts are fast.
2. **Vector search** - vectors are loaded into memory; a question is embedded and compared by cosine similarity.
3. **Answering** - the best document chunks, matching products (live price and stock) and the customer's own recent orders go into the prompt. The model is told to answer only from this context, so it does not invent policies.
4. **Safety** - per-IP rate limit on the chat endpoint (20 messages/minute) protects your API credits.

### Offline answers (no API credit needed)

When no LLM is available the assistant still answers: it greets, reports order status for logged-in users, suggests products
(it understands budgets such as "gift under Rs. 2000") and extracts only the sentences that answer the question from the PDFs.
With an API key the same retrieval feeds the LLM for natural, conversational replies.

### Product images

Every demo product has an illustration in `frontend/public/products/<product-name-slug>.svg`. To use your own photos, set the
product's `imageUrl` (any URL) or drop a file named after the slug of the product name into that folder.

### Add your own knowledge

- Drop PDFs into `backend/src/main/resources/knowledge/` and restart, **or**
- log in as admin and open **Knowledge base** to upload PDFs without restarting.

To regenerate or edit the sample company documents: `pip install reportlab && python scripts/generate_knowledge_pdfs.py`.

## Configuration (all optional)

Set as environment variables or in `backend/.env`. Nothing needs to be edited in the code to go live.

| Variable | Default | Purpose |
|---|---|---|
| `PORT` | `8080` | HTTP port (hosting platforms set this for you) |
| `DB_URL` | built from the values below | Full JDBC URL (for managed MySQL) |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `shopsphere` | MySQL location |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / `root` | MySQL credentials |
| `OPENAI_API_KEY` | empty (offline mode) | Enables full AI |
| `OPENAI_BASE_URL` | `https://api.openai.com/v1` | Any OpenAI-compatible API |
| `OPENAI_CHAT_MODEL` | `gpt-4o-mini` | Chat model |
| `OPENAI_EMBEDDING_MODEL` | `text-embedding-3-small` | Embedding model |
| `JWT_SECRET` | random per start | 32+ characters; set it to keep logins across restarts |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | `admin@shopsphere.com` / `Admin@123` | Admin account created on first start |
| `CORS_ORIGINS` | `*` | Allowed website origins (comma separated) |

Frontend (build-time, optional): `VITE_API_URL` (default `/api`) and `VITE_CURRENCY` (default `INR`) - see `frontend/.env.example`.

## Going live

Before you publish, set at least `ADMIN_PASSWORD`, `JWT_SECRET`, the database variables and `OPENAI_API_KEY`.

### Option A - one JAR (simplest)

```bash
./scripts/build-fullstack.sh        # Windows: scripts\build-fullstack.bat
java -jar backend/target/shopsphere.jar
```

The JAR serves the API **and** the website on one port. Deploy it on any host that runs Java (a VPS, Render, Railway, AWS Elastic Beanstalk, ...) with a MySQL database and the variables above.

### Option B - separate hosting

- **Backend**: deploy `backend/` to a Java host (build command `mvn -DskipTests package`, start command `java -jar target/shopsphere.jar`) and attach a managed MySQL (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
- **Frontend**: deploy `frontend/` to Netlify, Vercel or similar (build `npm run build`, output `dist`). Set the environment variable `VITE_API_URL=https://YOUR-BACKEND/api`. SPA rewrite files (`_redirects`, `vercel.json`) are already included.
- Optionally set `CORS_ORIGINS=https://your-frontend-domain`.

Use HTTPS in production (your host or a reverse proxy normally provides it).

## API overview

| Method | Path | Auth |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | public |
| GET | `/api/auth/me` | user |
| GET | `/api/products?category=&q=` | public |
| GET | `/api/products/{id}`, `/api/categories` | public |
| GET | `/api/products/search?q=` (AI smart search) | public |
| POST | `/api/chat` `{message, history}` | public (richer answers when logged in) |
| POST / GET | `/api/orders` | user |
| GET / POST / DELETE | `/api/admin/knowledge` | admin |
| GET | `/api/health` | public |

## Troubleshooting

- **Windows: "An Application Control policy has blocked this file" (rollup / esbuild)** - the project already uses the pure-JavaScript
  (WASM) builds of rollup and esbuild via `overrides` in `frontend/package.json`. Delete `frontend/node_modules` and
  `frontend/package-lock.json`, then run `npm install` again. If it still fails, use the bundled site at http://localhost:8080.
- **Backend log says "429 ... no credits" / "AI provider refused the request"** - your OpenAI key has no credit or is invalid.
  The app automatically switches to offline mode (local embeddings, retrieved answers) so the chatbot keeps working.
  Add credit or fix the key and restart the backend to get full AI answers.
- **`Communications link failure` / `Connection refused`** - MySQL is not running or the port is wrong.
- **`Access denied for user`** - set the correct `DB_USERNAME` / `DB_PASSWORD` in `backend/.env`.
- **Port 8080 or 5173 already in use** - set `PORT=8081` (and `VITE_PROXY_TARGET=http://localhost:8081` for the frontend dev server).
- **Chat says it cannot reach the AI service** - check `OPENAI_API_KEY`, your internet connection and account credit; the backend log shows the exact error.
- **Log out after every backend restart** - set a fixed `JWT_SECRET`.

## Limitations and next steps

- Payments are simulated. Integrate Razorpay, Stripe or similar for real payments.
- The vector index is in memory (great up to tens of thousands of chunks). For millions, move to pgvector, Qdrant or similar.
- Only text PDFs are supported (scanned images need OCR).
- Product management (create/edit) is not in the admin UI yet.
