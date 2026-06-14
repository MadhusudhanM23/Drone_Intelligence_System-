# 🚁 Master AI Study Guide: Drone Intelligence System

This document is your **Complete Learning Path and System Context Prompt**. It is designed for you to learn the project from scratch, understand *why* every technical decision was made (including React hooks), and easily feed this context to an AI to help you prepare for interviews.

---

## 1. What is this Project?

The **Drone Intelligence System** is a full-stack, AI-powered regulatory and mathematical analysis platform. 
It acts as India's premier drone knowledge hub, allowing users to:
1. **Chat with AI:** Ask questions about Indian DGCA drone rules using a RAG pipeline.
2. **Calculate Metrics:** Instantly calculate Drone Flight Time and Business ROI.
3. **Check Compliance:** Verify if a drone flight is legal in India.
4. **Monitor Real-Time Data:** View live telemetry and system metrics via WebSockets.

---

## 2. Tech Stack: What We Used & WHY

We chose specific tools to maximize performance and simplify the architecture.

* **Frontend:** React 19 (Single Page Application)
  * *Why?* React provides component-based architecture for reusable UI. We used standard React instead of Next.js because we needed a lightweight, Client-Side Rendered (CSR) dashboard that doesn't require heavy Server-Side Rendering (SSR) SEO optimization.
* **Backend:** FastAPI (Python)
  * *Why not Flask or Django?* FastAPI is natively asynchronous (`async/await`), making it incredibly fast for AI streaming and handling WebSocket connections. It also automatically generates Swagger API documentation.
* **Database:** ChromaDB (Vector Database) & Local CSVs
  * *Why ChromaDB?* Traditional SQL databases search by exact keywords. ChromaDB searches by *mathematical meaning* (semantic similarity), which is required for AI to understand the context of drone regulations.
* **AI Model:** Google Gemini 2.0 Flash
  * *Why?* Extremely fast inference speeds and a generous free tier compared to OpenAI's GPT-4, making it perfect for real-time chat.
* **Real-time Engine:** WebSockets
  * *Why not HTTP Polling?* Polling the server every 3 seconds wastes bandwidth and battery. WebSockets keep a single, open TCP line so the server can *push* live alerts instantly.

---

## 3. React Hooks Deep Dive: The "Why"

In interviews, you will be asked why you used certain React features. Here are the exact architectural decisions we made:

### `useEffect` vs `useMemo`
* **`useEffect` (Side Effects):** We use this when our component needs to interact with the "outside world". 
  * *Example in our project:* We use `useEffect` in the Chat page to subscribe to the WebSocket, and in the Calculator page to create a **300ms Debounce timer** (delaying the API call until the user stops typing).
  * *Why not `useMemo` here?* Because `useMemo` cannot handle asynchronous network requests or timeouts; it is strictly for synchronous data processing.
* **`useMemo` (Performance Optimization):** We use this to cache (memoize) expensive mathematical calculations or complex filtering so they don't re-run on every render.
  * *Example:* If we have an array of 5,000 drone models on the `DatabasePage.jsx` and we need to filter them by category and sort them by price, we wrap that filtering logic in `useMemo`. 
  * *Why not `useEffect`?* `useEffect` would require saving the filtered list into a `useState`, causing an unnecessary double-render. `useMemo` calculates it during the render cycle instantly.

### `useRef` vs `useState`
* **The WebSocket Implementation (`useWebSocket.js`):** We store the active WebSocket connection inside a `useRef(null)`.
  * *Why not `useState`?* If we put the WebSocket inside `useState`, every time the connection pinged, it would trigger a complete UI re-render of the entire app. `useRef` acts as a silent "box" that holds data across renders *without* triggering a UI refresh.

### Context API (`ThemeContext`, `ActivityContext`) vs Redux
* *Why?* Redux requires massive boilerplate (Actions, Reducers, Store). Our global state is simple: Dark/Light Mode and a list of 20 recent user activities. React's native Context API is built-in, lightweight, and perfect for this scale.

---

## 4. Deep Dive: Folder Structure & Files

### Frontend (`drone-intel-dashboard/src/`)
* **`App.js` & `index.js`:** The entrance gates. They wrap the app in Context Providers and establish React Router navigation.
* **`context/`:** Holds global state (Theme, User Activity).
* **`hooks/useWebSocket.js`:** Custom hook that implements an **Exponential Backoff Algorithm**. If the server dies, it waits 2s, then 4s, then 8s to reconnect, protecting the server from getting DDOS'd by its own clients when it boots up.
* **`services/`:** Centralized API fetchers. 
  * *Genius Feature:* `calculatorService.js` has an **Offline Fallback**. If the FastAPI backend goes down, the React service catches the network error and runs the physics/ROI math locally in JavaScript!

### Backend (`api/`) & AI (`rag/`)
* **`api/main.py`:** The FastAPI core. Manages CORS and handles the WebSocket broadcasting loop.
* **`api/routes/`:** The controllers. (`chat.py`, `drones.py`, `roi.py`, `upload.py`).
* **`rag/ingest_data.py`:** Reads our raw `.txt` files of Indian Drone Rules, chunks them into 800-character segments, converts them to mathematical vectors using a local `MiniLM-L6-v2` model, and saves them to ChromaDB.
* **`rag/rag_service.py`:** The brain. Takes a user query, searches ChromaDB for the Top 5 most relevant regulation chunks, pastes them into a strict prompt, and asks Gemini to generate a response.

---

## 5. System Connections: How it all wires together

Here is the exact lifecycle of a Chat Request in our system:

1. **User Types:** User asks *"Can I fly a drone at night?"* in React (`ChatPage.jsx`).
2. **React Fetch:** React calls `POST http://localhost:8000/api/chat/message`.
3. **FastAPI Receives:** The request hits `api/routes/chat.py` and is routed to `rag_service.py`.
4. **Vector Search:** The backend converts the question into a vector and queries ChromaDB. ChromaDB returns 5 text chunks related to "night flying regulations".
5. **LLM Generation:** `rag_service.py` sends the 5 chunks + the user question to Google Gemini via API.
6. **Response:** Gemini replies *"No, under DGCA rules, night flying requires special permission..."*. FastAPI sends this JSON back to React.
7. **UI Update:** React updates the state array, and the chat UI automatically scrolls to the bottom to show the new message.

---

## 6. Your Learning Path (How to Prepare & Practice)

To truly master this project, follow this step-by-step path from scratch. Use this guide as your roadmap.

### Phase 1: The UI Shell
1. Read `App.js` and `index.js`. Understand how React Router is set up.
2. Read `ThemeContext.jsx`. Notice how it toggles the `data-theme` HTML attribute instead of using heavy CSS-in-JS.
3. Review `HomePage.jsx` and look at how reusable components (`GlassCard`, `StatCard`) are imported and used.

### Phase 2: Services & State
1. Study `services/calculatorService.js`. Look at the `catch` block to understand how the offline fallback logic works.
2. Study `hooks/useWebSocket.js`. Trace the logic for `reconnectAttemptsRef` to understand Exponential Backoff.
3. Read `CalculatorsPage.jsx`. Look for the `useEffect` block containing `setTimeout` to understand **Keystroke Debouncing**.

### Phase 3: The AI Backend
1. Look at `rag/ingest_data.py`. Understand what chunking is and why overlapping chunks are necessary (to preserve sentence context).
2. Look at `rag/vector_database.py`. Understand why the Singleton pattern is used (to prevent SQLite database locking).
3. Look at `rag/rag_service.py`. See how the "Fast Path" is implemented (answering "Hi" instantly without calling Gemini to save API costs).

### Phase 4: Final Interview Prep
Upload this very document to an AI and prompt it: 
*"I am preparing for a technical interview on my full-stack AI project. Based on this study guide, grill me with difficult technical questions about my React architecture, my offline-fallback services, and my RAG pipeline's ingestion process. Ask one question at a time and evaluate my answers."*
