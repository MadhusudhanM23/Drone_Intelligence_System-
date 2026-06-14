The Master Architectural Handbook: Complete Reference & Guide
Welcome to the Complete Architectural & Folder Blueprint for the Drone Intelligence System.

This handbook is designed as a self-contained master reference manual. It details how the entire project is structured, how every single file connects to others, how data flows end-to-end, and how to set up the system completely from scratch.

You can save this guide and feed it to any other AI assistant as a "system context prompt," allowing you to upload files individually and learn or modify the code step-by-step.

Module 1: System Architecture & Data Flows
The Drone Intelligence System is a full-stack, AI-powered regulatory and mathematical analysis platform. Below is a comprehensive visualization of how its components interact.

[ USER CLIENT / BROWSER ]
                                                │
                                                ▼ (Accesses Port 80)
┌────────────────────────────────────────────────────────────────────────────────────────┐
│                              FRONTEND CONTAINER (Nginx)                                │
│                                                                                        │
│   ┌───────────────────────┐          ┌────────────────────────┐                        │
│   │    Static React Web   │          │  Nginx Reverse Proxy   │                        │
│   │   (HTML, CSS, JS)     │          │  (Port 80 to Port 8000)│                        │
│   └───────────┬───────────┘          └───────────┬────────────┘                        │
│               │                                  │                                     │
│               ▼ (Reads from Contexts)            ├──► API proxy (/api/*)               │
│   ┌───────────────────────┐                      └──► WebSocket proxy (/ws)            │
│   │    Global Contexts    │                              │                             │
│   │  - ThemeContext       │                              │                             │
│   │  - ActivityContext    │                              │                             │
│   └───────────────────────┘                              │                             │
└──────────────────────────────────────────────────────────┼─────────────────────────────┘
                                                           │ (Binds via Docker Bridge)
                                                           ▼
┌────────────────────────────────────────────────────────────────────────────────────────┐
│                           BACKEND CONTAINER (FastAPI / Port 8000)                      │
│                                                                                        │
│       ┌─────────────────────────────────────────────────────────────────────────┐      │
│       │                              FastAPI Router                             │      │
│       │                 (/api/chat, /calculate/flight-time, etc.)               │      │
│       └───────┬─────────────────────────────────────────────────────────┬───────┘      │
│               │                                                         │              │
│               ▼ (RAG Chat Operations)                                   ▼ (CSV Reads)  │
│       ┌───────────────────────┐                                 ┌───────────────┐      │
│       │      rag_service      │                                 │ Structured DB │      │
│       │ (Similarity Engine)   │                                 │ (Pandas CSV)  │      │
│       └───────┬───────────────┘                                 └───────────────┘      │
│               │                                                                        │
│               ├─────────────────────────┐                                              │
│               ▼ (Semantic Searches)     ▼ (Text Generation)                            │
│       ┌───────────────────────┐ ┌───────────────┐                                      │
│       │       ChromaDB        │ │ Google Gemini │                                      │
│       │   (Vector Database)   │ │  2.0 Flash   │                                      │
│       └───────────────────────┘ └───────────────┘                                      │
└────────────────────────────────────────────────────────────────────────────────────────┘
The 4 Major Operational Flows
1. Real-Time Telemetry Flow (WebSocket Engine)
Start: The user loads HomePage.jsx. React runs the useWebSocket hook, opening a full-duplex persistent line to ws://localhost:8000/ws/kpi.
Middle: FastAPI executes an asynchronous event loop inside main.py. Every 3–8 seconds, it randomly simulates a telemetry update (such as Active Drones fluctuating or a new mission starting) and broadcasts this as a JSON packet down the channel.
End: The browser parses the socket JSON, modifies React's local state, and instantly updates the UI (flashing badges and updating numbers) without requesting page refreshes.
2. Chat Request Flow (RAG Pipeline)
Start: The user inputs a regulatory query (e.g., "How do I register a Micro drone in India?") in ChatPage.jsx.
Ingestion Guard: FastAPI receives the request payload. If the database count is 0 on launch, it intercepts the call, triggers ingest_data.py, chunk-splits the raw documents, generates local vector embeddings, and populates ChromaDB before answering.
The Semantic Match: The backend converts the user's string into a 384-dimensional mathematical vector using a local embedding model (all-MiniLM-L6-v2). It queries ChromaDB to retrieve the Top 5 most similar text chunks using cosine similarity.
LLM Synthesis: The backend packages the retrieved chunks inside a strict prompt, calls the Google Gemini 2.0 Flash API, and sends the formatted answer (with source citations) back to the UI.
3. Mathematical Operations Flow (Calculators)
Start: The user types parameters into forms in CalculatorsPage.jsx.
Optimization: A 300ms debounce timer delays execution until typing pauses to prevent flooding the server with incomplete API requests.
Calculations: FastAPI processes input parameters through Pydantic data schemas and applies the formulas:
Flight Time: ((Battery Capacity / (Total Drone Weight * 0.15)) * Weather Multiplier)
ROI: Calculates monthly profits and determines break-even months: Initial Investment / Monthly Profit.
Fallback Protection: If the API fails or is offline, the service catch handler runs the formulas locally in JavaScript, returning the identical JSON model.
4. File Ingestion Flow (User Document Upload)
Start: A user uploads a .txt file via ChatPage or RegulationsPage.
Processing: The FastAPI upload route generates a unique timestamp prefix to prevent file naming collisions. It saves the physical copy inside data/uploaded_documents/.
Embedding Sync: The backend runs the chunking and vectorization routine on the new document and adds its segments to the active ChromaDB collection. The chatbot can instantly answer queries based on the newly uploaded information.
Module 2: The Master Folder Directory Map
Here is the exact layout of the repository, categorized by clean software engineering layers:

e:\Drone-Intelligence-System-main
│   .env                        ← Secrets and configuration keys (GEMINI_API_KEY)
│   .env.example                ← Template configuration file
│   docker-compose.yml          ← Multi-container orchestration config
│   Dockerfile.backend          ← Image builder setup for the FastAPI server
│   Dockerfile.frontend         ← Image builder setup for Nginx serving the React bundle
│   nginx.conf                  ← Reverse proxy, static server, and WebSocket router config
│   requirements.txt            ← Backend Python dependencies
│   docker-deploy.bat           ← Windows deployment helper script
│   docker-deploy.sh            ← Linux/macOS deployment helper script
│
├───api                         ← Backend API Layer (FastAPI Server)
│   │   main.py                 ← Server entrypoint, middleware, and WebSocket engine
│   └───routes                  ← Route Controllers (Pydantic schemas & routes)
│           analytics.py        ← Analytics processing route
│           chat.py             ← AI/RAG query endpoint
│           compliance.py       ← DGCA rules verification logic
│           drones.py           ← Retrives processed drone catalog records
│           flight_time.py      ← Flight duration equations
│           regulations.py      ← Standard regulatory limits lookup
│           roi.py              ← Financial forecasting formulas
│           upload.py           ← Handles runtime document uploads
│
├───data                        ← Storage & Database Layer
│   ├───chromadb                ← Persistent SQLite-backed Vector DB files
│   ├───processed               ← Static CSV tables (Drones, Companies, Regulations)
│   ├───raw                     ← Ground-truth text laws for RAG chatbot
│   ├───synthetic               ← Simulated flight datasets for frontend testing
│   └───uploaded_documents      ← Stores user-uploaded documents at runtime
│
├───rag                         ← RAG (Business Logic & ML Layer)
│       ingest_data.py          ← Document chunker, embedding generator, and database loader
│       rag_service.py          ← Prompt constructor, Gemini API integrator, and fallback engine
│       vector_database.py      ← ChromaDB wrapper using Singleton database connections
│
└───drone-intel-dashboard       ← Frontend UI Layer (React 19 SPA)
    ├───public                  ← HTML file templates and assets
    └───src                     ← React Source Folder
        │   App.js              ← Routing manager and global Context wrapper
        │   index.js            ← Mounts the React Virtual DOM root
        │   App.css             ← Core App-level layout overrides
        │   index.css           ← Base css resets
        │
        ├───components          ← Modular Component Parts
        │   ├───common          ← Standard reusable UI nodes
        │   │       ActionButton.jsx   ← Customized glassmorphic action buttons
        │   │       FloatingChatBot.jsx← Standalone local mock assistant
        │   │       GlassCard.jsx      ← Reusable glassmorphism wrapper card
        │   │       Icons.jsx          ← Central SVG icon repository (Lucide alternatives)
        │   │       LiveNotification.jsx← Flashing alert items for real-time notifications
        │   │       StatCard.jsx       ← KPI display component with trend lines
        │   │       WeatherWidget.jsx  ← Live weather modifier controller
        │   │
        │   └───Footer / Navbar  ← Layout blocks
        │
        ├───context             ← Global State Providers
        │       ActivityContext.jsx    ← Captures user activities in localStorage
        │       ThemeContext.jsx       ← System-wide Light/Dark mode state
        │
        ├───hooks               ← Custom React Hooks
        │       useWebSocket.js        ← Handles WebSocket stream with exponential backoff
        │
        ├───pages               ← Full page templates
        │       AnalyticsPage.jsx      ← Visualizes statistics and recent actions
        │       CalculatorsPage.jsx    ← Multi-calculator interface (Flight, ROI, Compliance, Selector)
        │       ChatPage.jsx           ← Main RAG Chat interface with backup downloads
        │       DatabasePage.jsx       ← Searchable drone model catalog
        │       RegulationsPage.jsx    ← Color-coded legal guide
        │       HomePage.jsx           ← Main Dashboard entrance portal
        │
        └───services            ← HTTP and Client Fallback Services
                calculatorService.js   ← Dispatches math operations (includes offline math handles)
                chatService.js         ← Interfaces chatbot and health APIs (includes Timeout handles)
                profileService.js      ← Caches user data (Cache-Aside pattern + LocalStorage)
Module 3: File-by-File Blueprint (Folder Connection Guide)
Every key file in the codebase is documented below with its purpose, main operations, performance optimizations, and relationship connections.

SECTION A: BACKEND CORE CODEFILES (FastAPI & RAG)
1. api/main.py
Purpose: The entry point for the FastAPI server. Initializes route nodes, sets up CORS middleware policies, registers API routers, and acts as the live WebSocket broadcaster.
Core Operations:
Runs @app.on_event("startup") checking ChromaDB counts. If empty, triggers data ingestion.
Configures CORSMiddleware restricting cross-origin requests.
Implements ConnectionManager to keep track of active WebSocket connections.
Exposes /ws/kpi which generates mock telemetry alerts using an async loop (asyncio.sleep) and broadcasts them to listeners every 3–8 seconds.
Performance Optimizations:
Keeps the WebSocket loop fully non-blocking (asyncio) so other HTTP requests are processed instantly.
Restricts origin access to localhost domains, reducing cross-site injection vulnerabilities.
Connection Links:
Integrates routes in api/routes/.
Calls rag_service.py and vector_database.py during startup.
Feeds real-time alerts directly to the frontend 

useWebSocket.js
.
2. rag/vector_database.py
Purpose: Acts as the persistent wrapper interface for ChromaDB vector operations.
Core Operations:
Employs the Singleton Design Pattern via get_vector_db() to maintain a single global connection pool, preventing multi-instance SQLite database locking conflicts.
Initializes the all-MiniLM-L6-v2 sentence-transformer model locally.
Wraps searches in a threading.Thread with a 30-second execution time queue to prevent API request blockages if the vector database hits a lock.
Performance Optimizations:
Offloads vector queries to a daemon thread to protect the async event loop of FastAPI.
Disables anonymous telemetry to prevent outgoing WAN latency during local database evaluations.
Connection Links:
Writes to persistent file paths in data/chromadb/.
Called by rag/ingest_data.py and rag/rag_service.py.
3. rag/ingest_data.py
Purpose: Reads raw regulations text, divides them into segments, builds metadata parameters, and populates the database.
Core Operations:
Reads plain-text files from data/raw/.
Splits files into segments using customized overlap bounds (e.g., Rules: 800 characters with 150 overlap).
Executes a fallback cascade: attempts OpenAI embeddings, falling back to local MiniLM embeddings if API keys are missing.
Performance Optimizations:
Uses chunk-split overlap boundary logic to preserve context across splits, ensuring the AI model gets cohesive, meaningful information.
Runs single-batch insertions into ChromaDB to avoid slower iterative writes.
Connection Links:
Sources text from files inside data/raw/.
Calls vector_database.py to add documents.
4. rag/rag_service.py
Purpose: Orchestrates the core RAG lifecycle: retrieves information, builds prompts, and calls Gemini.
Core Operations:
Checks inputs against a "fast-path" greeting array to handle simple messages instantly, bypassing expensive AI calls.
Converts user questions to vectors and queries ChromaDB for the top 5 matches.
Constructs prompts using markdown context guides and queries Gemini 2.0 Flash with a strict 15-second timeout window.
Fallback System: If Gemini is offline, it extracts raw matching text chunks from ChromaDB and returns them directly. If no database exists, it uses keyword fallbacks.
Performance Optimizations:
Fast-path checking reduces AI pricing overhead and reduces latency to <2ms for greetings.
Enforces a 15-second timeout via the Google AI SDK to prevent hanging requests.
Connection Links:
Interfaces with vector_database.py and the Google Generative AI SDK.
Returns structured answers to api/routes/chat.py.
5. api/routes/chat.py
Purpose: Exposes HTTP endpoints for AI RAG chatbot operations and health checks.
Core Operations:
Defines POST /api/chat/message accepting prompt text and history arrays.
Passes inputs to rag_service.py and returns the resulting answer along with citations.
Defines GET /api/chat/health returning system stats and configuration statuses.
Performance Optimizations:
Filters history data to pass only the last 10 messages, minimizing tokens sent to the LLM.
Connection Links:
Communicates directly with rag_service.py.
6. api/routes/upload.py
Purpose: Manages file uploads, saving documents locally and indexing them in ChromaDB.
Core Operations:
Exposes POST /api/chat/upload to handle text document uploads.
prepends a timestamp to files and saves them in data/uploaded_documents/.
Chunks and vectorizes the uploaded file to update the vector database in real time.
Performance Optimizations:
Cleans up file reading buffers to avoid memory leaks when processing large documents.
Connection Links:
Saves files directly to data/uploaded_documents/.
Updates ChromaDB using vector_database.py.
SECTION B: FRONTEND CLIENT CODEFILES (React 19 Dashboard)
7. drone-intel-dashboard/src/App.js
Purpose: Manages client-side routing, handles base CSS styles, and wraps the app with global contexts.
Core Operations:
Wraps the DOM inside ThemeProvider and ActivityProvider so state variables are accessible at any depth.
Establishes routing for pages (HomePage, ChatPage, CalculatorsPage, RegulationsPage, DatabasePage, AnalyticsPage).
Embeds static components like the global Navbar and the FloatingChatBot.
Performance Optimizations:
Configured with React Router future flags (v7_startTransition and v7_relativeSplatPath) to prepare the codebase for smooth transitions.
Connection Links:
Wraps and connects all subpages, context providers, and styles.
8. drone-intel-dashboard/src/context/ThemeContext.jsx
Purpose: Manages light/dark mode preferences and saves settings in the browser.
Core Operations:
Checks local storage on mount to load theme preferences, defaulting to dark mode.
Listens to toggles and updates the data-theme attribute on document.documentElement to apply global CSS variable overrides.
Performance Optimizations:
Uses Lazy State Initialization useState(() => { ... }) to perform the local storage read only once when mounting.
Swapping themes via a CSS selector attribute is hardware-accelerated, avoiding heavy JavaScript rendering tree recalculations.
Connection Links:
Bound in App.js and consumed globally using the custom useTheme() hook.
9. drone-intel-dashboard/src/context/ActivityContext.jsx
Purpose: Tracks user actions persistently to build analytics dashboards.
Core Operations:
Manages an array of user activities (searches, calculations, tab selections).
Exposes addActivity(action, icon) to append new items with a timestamp, auto-saving them to local storage.
Implements dynamic time calculations (e.g., Just now, 5 mins ago).
Performance Optimizations:
Restricts logs to the last 20 entries (.slice(0, 20)) to protect storage read/write performance.
Connection Links:
Bound in App.js and consumed by any page logging user events.
10. drone-intel-dashboard/src/hooks/useWebSocket.js
Purpose: Manages a resilient, live WebSocket data connection to update dashboard metrics.
Core Operations:
Uses useRef to store WebSocket references and keep timeouts persistent across component re-renders.
Implements an Exponential Backoff Reconnection Algorithm that doubles connection retry times (from 2 seconds up to 30 seconds) on connection loss.
Performance Optimizations:
Returns a cleanup callback in useEffect that closes the active socket connection and clears any active timers, preventing memory leaks when navigating away from the page.
Connection Links:
Connects to /ws/kpi and powers real-time metrics on dashboard pages.
11. drone-intel-dashboard/src/services/calculatorService.js
Purpose: Handles calculations (flight time, ROI) by calling backend APIs, with robust offline fallbacks.
Core Operations:
Enforces a 5-second timeout on requests using AbortController.
Offline Fallback: If the backend is unreachable, the catch handler intercepts the call and runs the calculations directly in JavaScript, matching the backend's JSON return structure exactly.
Performance Optimizations:
Instantly recovers from network issues without crashing the UI, providing a seamless user experience.
Connection Links:
Consumed directly by CalculatorsPage.jsx.
12. drone-intel-dashboard/src/services/profileService.js
Purpose: Fetches administrator profile data and dashboard metrics, managing a local cache.
Core Operations:
Implements the Cache-Aside Pattern: searches local storage cache first to show immediate statistics, then updates data asynchronously from backend APIs.
Falls back to hardcoded default statistics if both network and cache are unavailable.
Performance Optimizations:
Enables a rapid First Contentful Paint by loading cached data immediately, skipping unnecessary loading spinners.
Connection Links:
Powers metrics display components.
13. drone-intel-dashboard/src/pages/CalculatorsPage.jsx
Purpose: Serves as the interactive dashboard workspace for calculations, compliance checking, and drone selection.
Core Operations:
Flight Time Calculator: Computes flight ranges and duration adjusting for weather.
Compliance Checker: Evaluates weight profiles, matching them to regulatory categories and listing required permits.
Drone Selector: Uses an intelligent scoring algorithm to evaluate and rank drone models based on user constraints. If requirements are too strict, it falls back to a relaxed constraint algorithm to show the closest alternatives.
Performance Optimizations:
Uses a 300ms input debounce timer on values like battery capacity or operational cost, waiting until the user finishes typing before executing API requests to optimize server performance.
Connection Links:
Calls calculatorService.js and updates user actions via ActivityContext.jsx.
14. drone-intel-dashboard/src/pages/ChatPage.jsx
Purpose: Serves as the primary RAG chatbot page.
Core Operations:
Loads and saves conversation logs locally under drone-chat-history.
Displays system status badges based on whether Gemini is configured.
Renders typing indicators (userIsTyping) when the user is writing a message.
Export Engine: Allows users to download conversations as either formatted .txt scrolls or structured .json data files.
Performance Optimizations:
Calls window.URL.revokeObjectURL(url) immediately after downloads to release allocated browser memory, avoiding memory leaks.
Connection Links:
Communicates with chatService.js and updates recent action histories in the dashboard.
Module 4: Operations Manual (How to Run from Scratch)
METHOD 1: Fast Setup Using Docker (Recommended)
Make sure you have Docker Desktop installed and running on your Windows host.

1. Setup the Environment File
Create a .env file in the root directory:

bash
cp .env.example .env
Open .env in a text editor and add your API keys:

env
GEMINI_API_KEY=AIzaSyYourGeminiKeyHere
ENVIRONMENT=production
2. Trigger the Automated Docker Deployment
Open PowerShell at the root folder (e:\Drone-Intelligence-System-main) and run:

powershell
.\docker-deploy.bat deploy
What this command does under the hood:
Verifies Docker and Compose installations.
Creates your .env file if it's missing.
Initializes ChromaDB by running text ingestion on your text files.
Compiles both Dockerfile.backend and Dockerfile.frontend without using cached data.
Spins up both backend and frontend containers, connected via the virtual drone-network bridge.
3. Access the Active Application
🌐 React Web Dashboard: http://localhost
⚙️ FastAPI Swagger API Documentation: http://localhost:8000/docs
4. Monitor System Logs
To watch the combined system outputs in real time, run:

powershell
.\docker-deploy.bat logs
5. Stop the Containers
When you're finished, stop the active containers by running:

powershell
.\docker-deploy.bat stop
METHOD 2: Manual Local Setup (Without Docker)
Use this method if you want to run both the FastAPI server and the React dashboard directly on your host machine.

Prerequisites
Python 3.10 installed on your system.
Node.js (v18+) installed.
Step 1: Set Up and Start the FastAPI Backend
Navigate to the project root and create a virtual environment:
bash
python -m venv venv
Activate the virtual environment:
Windows: .\venv\Scripts\activate
Linux/macOS: source venv/bin/activate
Install the required Python packages:
bash
pip install -r requirements.txt
Create your .env file: Create .env in the root folder and add your configuration:
env
GEMINI_API_KEY=AIzaSyYourGeminiKeyHere
ENVIRONMENT=development
Initialize the Vector Database: Index the raw regulatory text files into ChromaDB before starting the server:
bash
python rag/ingest_data.py
Launch the FastAPI Server: Start the server on port 8000:
bash
uvicorn api.main:app --reload --port 8000
Verify it's running by visiting http://localhost:8000/docs.
Step 2: Set Up and Start the React Frontend
Navigate to the React application directory:
bash
cd drone-intel-dashboard
Install the package dependencies:
bash
npm install
Launch the React Development Server: Start the development server:
bash
npm start
This will open the application in your default browser at http://localhost:3000.
Module 5: AI Learner Checklist & Prompts
Use this section to master individual files by feeding them to another AI assistant. You can copy the template prompts below and upload the relevant code files to explore their implementation.

Prompt 1: Master the WebSocket Engine
Files to upload: api/main.py and drone-intel-dashboard/src/hooks/useWebSocket.js
Copy-Paste Prompt:
*"I have uploaded the FastAPI server backend file (main.py) and the custom React hook (useWebSocket.js). Please explain:

How does the server push dynamic events to the client using WebSocket connections?
How does the React hook's exponential backoff algorithm work when a disconnect is detected?
Show me how the variables wsRef and reconnectTimeoutRef are used, and why useRef was preferred over useState for storing persistent network resources."*
Prompt 2: Master the local RAG & Embedding Architecture
Files to upload: rag/vector_database.py, rag/ingest_data.py, and rag/rag_service.py
Copy-Paste Prompt:
*"I have uploaded the files that power our local Retrieval-Augmented Generation (RAG) system. Please explain:

How are text files parsed, chunked, and stored in ChromaDB using vector embeddings?
How does the local sentence-transformer model (all-MiniLM-L6-v2) generate embeddings without making external API calls?
How does the RAG search pipeline find relevant context to feed into the Google Gemini prompt, and how does the offline fallback system work if the Gemini API key is missing?"*
Prompt 3: Master the Resilient Client Services
Files to upload: drone-intel-dashboard/src/services/calculatorService.js and drone-intel-dashboard/src/services/profileService.js
Copy-Paste Prompt:
*"I have uploaded the frontend client service files that manage calculations and profile caching. Please explain:

How the offline calculation fallbacks work when the FastAPI backend is down, and how the returned object structure is kept consistent.
How the Cache-Aside pattern in profileService handles local storage caching and handles network failures.
Explain how AbortController is used to implement request timeouts, preventing the UI thread from hanging."*
Prompt 4: Master the Keystroke Debouncer & Selector Logic
Files to upload: drone-intel-dashboard/src/pages/CalculatorsPage.jsx
Copy-Paste Prompt:
*"I have uploaded the CalculatorsPage.jsx component. Please analyze:

How the input debouncer uses a 300ms setTimeout to prevent duplicate API requests when a user is typing values.
How the scoring and ranking algorithm in the Drone Selector works to evaluate models out of 100 based on price and weight.
How the relaxed constraint algorithm works to suggest alternative models when no exact matches are found."*