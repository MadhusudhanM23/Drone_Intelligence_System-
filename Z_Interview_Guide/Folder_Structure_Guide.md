# 📁 Drone Intelligence System — Folder & File Structure Guide

This guide breaks down every important folder and file in the codebase. It details its purpose, why it exists, how it connects to other files, what happens if it is deleted, and key talking points for your interview.

---

## 1. Architectural Categorization

Here is how the project folders are categorized by standard software development concepts:

*   **Frontend (UI Layer):** `drone-intel-dashboard/`
*   **Backend (Server Layer):** `api/`, `venv/`, `requirements.txt`
*   **APIs (Endpoints Layer):** `api/routes/` (includes `chat.py`, `compliance.py`, `drones.py`, `flight_time.py`, `regulations.py`, `roi.py`, `upload.py`, `analytics.py`)
*   **Services (Business Logic Layer):**
    *   *Backend:* `rag/rag_service.py` (AI orchestration), `rag/vector_database.py` (ChromaDB manager)
    *   *Frontend:* `drone-intel-dashboard/src/services/profileService.js` (caching requests)
*   **Models (Data Schemas):**
    *   *Backend schemas:* FastAPI Pydantic models (e.g. `FlightTimeRequest` in `api/routes/flight_time.py` and `ROIRequest` in `api/routes/roi.py`)
*   **Utilities (Helper functions):**
    *   *Backend helpers:* `quick_test.py`, `demo_tools.py`
    *   *Frontend helpers:* `drone-intel-dashboard/src/hooks/` (hooks like `useLocalStorage.js`, `useDebounce.js`)
*   **Configuration:** `.env`, `.env.example`, `pytest.ini`, `nginx.conf`, `drone-intel-dashboard/package.json`
*   **Middleware:** FastAPI's `CORSMiddleware` (defined in `api/main.py` lines 71-82) to allow cross-origin requests.
*   **Model Context Protocol (MCP):** `mcp_server/` (AI integration endpoint)

---

## 2. Detailed Breakdown of Folders

### 📂 Folder: `api/`
*   **Categorization:** Backend (APIs and Routes)
*   **Purpose:** Contains the FastAPI web server code that responds to frontend requests.
*   **Why it exists:** To separate server logic (handling web endpoints and socket connections) from AI/RAG system operations.
*   **Connections:** Imports services from the `rag/` folder and loads CSV files from `data/processed/`.
*   **If Removed:** The backend server will not run; the React frontend won't be able to retrieve dashboard metrics, check compliance, do calculations, or use the chatbot.
*   **Interview Point:** *"The `api` folder separates the REST endpoints and WebSocket server from the core AI retrieval pipelines, keeping the web routing layer clean and decoupled."*

### 📂 Folder: `rag/`
*   **Categorization:** Services (AI retrieval pipeline)
*   **Purpose:** Handles all AI-related functionality (chunking, local vector embeddings, similarity searches, and Gemini prompt creation).
*   **Why it exists:** Isolates the RAG (Retrieval-Augmented Generation) code so it can run independently or be tested without spinning up the web server.
*   **Connections:** Called by `api/routes/chat.py` to answer user questions, reads from `data/raw/`, and stores vectors in `data/chromadb/`.
*   **If Removed:** The AI Chatbot will break completely; user queries won't be matched against rules.
*   **Interview Point:** *"The `rag` folder is the core of our AI pipeline. It manages local ChromaDB databases and creates embeddings natively, separating AI concerns from simple HTTP server concerns."*

### 📂 Folder: `data/`
*   **Categorization:** Data Storage Layer
*   **Purpose:** Stores all static databases (CSV sheets of drones and regulations) and vector data files.
*   **Why it exists:** A centralized place for all raw and processed data, acting as the local disk database.
*   **Connections:** Read by `api/` routes (via Pandas) and written/read by `rag/` vector databases.
*   **If Removed:** All databases, regulations list, drone catalog, and AI memories disappear, leading to system startup failures.
*   **Interview Point:** *"We use a local `data` directory to store CSV datasets and persistent ChromaDB files, enabling zero-latency reads and zero-cost hosting."*

### 📂 Folder: `drone-intel-dashboard/`
*   **Categorization:** Frontend (UI Layer)
*   **Purpose:** The React 19 Single Page Application dashboard.
*   **Why it exists:** To provide an interactive visual workspace for calculating, chatting, and viewing drone metrics.
*   **Connections:** Communicates via HTTP fetch requests and WebSockets to the FastAPI backend running on port 8000.
*   **If Removed:** No user interface will exist; users would have to use terminal commands or raw curl calls.
*   **Interview Point:** *"The React frontend is styled with custom Vanilla CSS glassmorphic cards, utilizing context states for dark/light themes and custom hooks for real-time WebSocket feeds."*

### 📂 Folder: `mcp_server/`
*   **Categorization:** Model Context Protocol (MCP) Integration
*   **Purpose:** Implements the Anthropic Model Context Protocol to share calculation tools with external AI clients.
*   **Why it exists:** Allows standard desktop AI applications (like Claude Desktop) to run our flight-time, compliance, and ROI algorithms natively.
*   **Connections:** Reads calculations from `mcp_server/tools/` which share the same mathematical formulas as backend routers.
*   **If Removed:** External LLMs won't be able to call our calculations.
*   **Interview Point:** *"The MCP server provides standard stdio-based JSON-RPC tools, turning our drone equations into utilities that external LLMs can interact with programmatically."*

---

## 3. Detailed Breakdown of Key Files

### 📄 File: `api/main.py`
*   **Categorization:** Backend / Configuration & Routing
*   **Purpose:** The startup entry point for the FastAPI server.
*   **Why it exists:** Initializes the server, configures CORS, handles WebSocket connections, and registers all feature routers.
*   **Connections:** Connects the React client to routes inside `api/routes/` and triggers database checks on startup.
*   **If Removed:** The backend cannot start.
*   **Interview Point:** *"On startup, `main.py` checks if the vector database is empty and automatically triggers document ingestion, ensuring the database is self-initializing."*

### 📄 File: `rag/vector_database.py`
*   **Categorization:** Services (Database Wrapper)
*   **Purpose:** Manages ChromaDB collections, processes batch documents, and runs similarity queries.
*   **Why it exists:** Simplifies database actions down to basic python functions (`add_documents`, `query`, `get_collection_stats`).
*   **Connections:** Used by `rag/rag_service.py` and backend routes.
*   **If Removed:** The system cannot talk to ChromaDB.
*   **Interview Point:** *"To avoid blocking FastAPI's async event loop, the ChromaDB query inside `vector_database.py` is executed inside a daemon thread with a 30-second timeout safety."*

### 📄 File: `rag/rag_service.py`
*   **Categorization:** Services (AI Engine)
*   **Purpose:** Coordinates the "Retrieve -> Prompt -> Generate" sequence.
*   **Why it exists:** Holds the logic for constructing prompt headers and invoking the Google Gemini model.
*   **Connections:** Talks to `vector_database.py` and the Google Generative AI SDK.
*   **If Removed:** The AI Chat stops working.
*   **Interview Point:** *"I implemented a 'fast-path' inside `rag_service.py` to instantly reply to simple queries or greetings, avoiding unnecessary LLM API calls and reducing latency."*

### 📄 File: `drone-intel-dashboard/src/hooks/useWebSocket.js`
*   **Categorization:** Utilities (React Custom Hook)
*   **Purpose:** Manages the persistent WebSocket connection from the browser to `/ws/kpi`.
*   **Why it exists:** To push live updates automatically without freezing the frontend browser thread.
*   **Connections:** Hooks into dashboard display cards in React.
*   **If Removed:** React won't receive live telemetry updates.
*   **Interview Point:** *"The `useWebSocket` hook implements exponential backoff retry logic, meaning it scales its retry frequency from 2s up to 30s to protect server load during connection drops."*

### 📄 File: `.env`
*   **Categorization:** Configuration
*   **Purpose:** Stores sensitive environment configurations (Gemini API keys, database paths, LLM temperatures).
*   **Why it exists:** Keeps sensitive credentials outside of source control (git).
*   **Connections:** Loaded by `python-dotenv` on backend start.
*   **If Removed:** Gemini connections will fail due to missing keys.
*   **Interview Point:** *"We use `.env` files loaded dynamically at runtime, ensuring security keys are kept secure and separate from code repository commits."*

### 📄 File: `requirements.txt`
*   **Categorization:** Configuration (Dependencies)
*   **Purpose:** Lists all required Python packages and versions.
*   **Why it exists:** Allows other developers to duplicate the exact development environment.
*   **Connections:** Used by `pip install -r requirements.txt`.
*   **If Removed:** It becomes extremely difficult to replicate and install the correct backend library versions.
*   **Interview Point:** *"We lock major version numbers in `requirements.txt` (like FastAPI 0.104 and Pydantic 2.5) to prevent breaking changes during automated dependency installations."*
