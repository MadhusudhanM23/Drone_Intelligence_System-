# 🔄 Drone Intelligence System — End-to-End System Flow Guide

This guide details the lifecycle of a user request in the Drone Intelligence System. It tracks a user from opening the webpage to checking compliance, chatting with the AI, and experiencing background network recovery.

---

## 🚀 Step 1: User Opens the Application (The Handshake)

```
[Browser / User] ──── (Opens http://localhost:3000) ───▶ [React Frontend]
                                                               │
                                         ┌─────────────────────┴─────────────────────┐
                                         ▼ (HTTP GET)                                ▼ (WS Handshake)
                              [FastAPI /api/dashboard]                   [FastAPI /ws/kpi]
```

1. **Frontend Bootstrapping:** The user navigates to `http://localhost:3000`. React reads [App.js](file:///e:/Drone-Intelligence-System-main/drone-intel-dashboard/src/App.js), sets up the Router, and loads the active pages.
2. **Initial Fetch:** The dashboard calls two REST APIs on the FastAPI backend:
   * `GET /api/profile` to get user credentials (like role and email).
   * `GET /api/dashboard` to get historical metrics (total flights, certified drones).
3. **Establishing Live Feed:** The dashboard runs the custom hook `useWebSocket`. It sends a handshake request to `ws://localhost:8000/ws/kpi` to open a persistent communication line.
4. **Backend Startup Check:** On the server side, FastAPI confirms ChromaDB is initialized. If the database has 0 documents, it reads local text laws, chunks them, embeds them locally, and fills the database before accepting calls.

---

## 📊 Step 2: The Real-Time Telemetry Flow (WebSocket Feed)

This is how metrics like "Active Drones" update automatically:

```
[FastAPI Backend] ──(Generates Event every 3-8s)──▶ [WebSocket Manager] ──(Pushes JSON)──▶ [React Dashboard]
```

1. **Event Generator:** Every 3 to 8 seconds, an asynchronous loop in `api/main.py` randomly creates a new mission update, telemetry check, or weather alert.
2. **JSON Broadcast:** The server converts the telemetry metrics into a JSON packet and pushes it down the WebSocket line.
3. **Frontend Action:** The React `useWebSocket` hook catches the packet, parses the JSON, and updates the local state.
4. **Visual Rendering:** The state change triggers a React re-render. A notification badge flashes on the navigation bell, and cards on the dashboard flash blue showing updated metrics.

---

## 🤖 Step 3: The AI Chat Flow (RAG Search & AI Answer)

When a user asks: *"Do I need a remote pilot license for a 3kg drone?"*:

```
[React ChatPage] ──(POST /api/chat/message)──▶ [FastAPI backend]
                                                      │
                                                      ├──▶ Check Fast-Path (Greeting/Help?) ─Yes─▶ [Return Instant Reply]
                                                      │
                                                      ▼ [No]
                                            [Sentence-Transformers] ──(Convert query to vector)
                                                      │
                                                      ▼
                                            [ChromaDB Vector DB] ──(Find top 5 matching text chunks)
                                                      │
                                                      ▼
                                            [Google Gemini API] ──(Generates conversation answer)
                                                      │
                                                      ▼
[React ChatPage] ◀──(Return Answer + Source Citations)┘
```

1. **Sending Question:** The user types the question on the chat page. React makes an asynchronous `POST` request to `http://localhost:8000/api/chat/message`.
2. **Fast-Path Check:** The backend checks if the question is a basic greeting. If yes, it returns an instant hardcoded message, saving API costs.
3. **Vectorizing the Query:** If it is a real question, the backend uses the local embedding model `all-MiniLM-L6-v2` to convert the user's sentence into a 384-dimensional mathematical vector representing its semantic meaning.
4. **Querying ChromaDB:** The backend sends this vector to ChromaDB. ChromaDB compares it against all 74 stored document chunks using **Cosine Similarity** and returns the 5 closest chunks.
5. **Gemini Invocation:** The backend packages these 5 text paragraphs, appends strict instructions (e.g. *"Answer using ONLY the provided context"*), and sends the prompt to the **Google Gemini 2.0 Flash** API.
6. **Displaying Results:** Gemini returns the generated response. The backend forwards this response along with the source titles back to React, which renders the answer with citation links.

---

## 🧮 Step 4: The Calculator & Compliance Flow

When a user opens the calculator tab and enters numbers (battery mAh, weight, etc.):

```
[React UI Form] ──(POST /calculate/flight-time)──▶ [FastAPI Backend]
                                                         │
                                                         ▼
                                               [Pydantic Validation]
                                                         │
                                                         ▼
                                               [Mathematical Logic]
                                                         │
                                                         ▼
[React UI Display] ◀──(Return Rounded Results)───────────┘
```

1. **User Input:** The user enters numbers (e.g., Battery: 5000mAh, Payload: 0.5kg) and clicks "Calculate".
2. **API Payload:** React executes a `POST` request to `/calculate/flight-time` or `/check/compliance`.
3. **Pydantic Validation:** FastAPI uses Pydantic schemas (like `FlightTimeRequest`) to check the payload. If the user sent a string instead of a number, the server immediately returns a `422 Unprocessable Entity` validation error.
4. **Running Logic:** If valid, the backend runs the formulas:
   * *Flight Time:* Divides battery capacity by total weight and adjusts for weather modifiers.
   * *Compliance Check:* Evaluates the drone weight against legal thresholds (Nano: <250g, Micro: <2kg) and checks if the location is near airport keywords.
5. **JSON Return:** The backend responds with rounded numbers and recommendations, which React updates on the screen.

---

## 🛡️ Step 5: Response & Error Handling (How the system survives failures)

Interviewers love robustness. Here is how the system handles errors at every level:

### 1. What if Gemini API is Down or Rate-Limited?
* **Problem:** Google Gemini API throws a quota limit error or fails to respond.
* **Recovery Flow:** The code catches this error. Instead of crashing, it triggers `_generate_context_based_answer()`. This extracts raw text chunks directly from local ChromaDB search results, formats them under their document names, and returns them to the user with a note: *"AI-enhanced search is currently offline. Here is the raw data matching your query."*

### 2. What if the Backend Server Restarts or the Internet Drops?
* **Problem:** The WebSocket connection drops.
* **Recovery Flow:** The React `useWebSocket` hook catches the disconnect event. It immediately triggers a backup reconnect attempt. To protect the backend from a flood of requests, it runs an **Exponential Backoff** retry logic. It waits 2 seconds, then 4 seconds, then 8 seconds, up to 30 seconds, for a maximum of 10 attempts.

### 3. What if a Network Request Fails?
* **Problem:** An API request to load the user profile fails.
* **Recovery Flow:** The frontend profile service uses an `AbortController` set to a **3-second timeout**. If the fetch is too slow or fails, it catches the error, loads cached user profiles from `localStorage`, and keeps the dashboard active.

### 4. CORS (Cross-Origin Resource Sharing) Security
* **Problem:** Malicious websites trying to execute requests on our backend.
* **Recovery Flow:** FastAPI's `CORSMiddleware` explicitly verifies origin headers. It only permits requests originating from `http://localhost:3000` or `3001`, blocking unauthorized requests.
