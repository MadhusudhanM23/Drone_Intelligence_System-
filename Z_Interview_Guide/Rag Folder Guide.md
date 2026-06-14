# 📁 `rag/` Folder — Complete Guide

> **The Brain & Memory of the Drone Intelligence System**

---

## 🗂️ Files at a Glance

```
rag/
├── ingest_data.py      ← Reads raw text files → chunks → stores in ChromaDB
├── rag_service.py      ← Handles user questions → finds context → calls Gemini AI
└── vector_database.py  ← Manages ChromaDB (add, query, clear documents)
```

---

## 1. 🎯 PURPOSE

The `rag/` folder implements **Retrieval-Augmented Generation (RAG)** — the core AI intelligence of the system.

| File | Job in One Line |
|---|---|
| `ingest_data.py` | Prepares and loads knowledge into the AI's memory |
| `vector_database.py` | The memory itself — stores and retrieves knowledge as vectors |
| `rag_service.py` | The brain — takes a question, finds relevant memory, generates an answer |

**Why RAG instead of plain ChatGPT/Gemini?**
> A general LLM knows nothing specifically about Indian drone rules or your business data. RAG gives the AI **your own knowledge** — so answers are accurate, domain-specific, and up-to-date.

---

## 2. ⚙️ LOGIC — How Each File Works

### 📄 `ingest_data.py` — The Librarian

**What it does:** Reads all `.txt` files from `data/raw/`, breaks them into chunks, converts to vectors, stores in ChromaDB.

**Step-by-step flow:**
```
1. Load text file  →  load_text_data(file_path)
2. Split into overlapping chunks  →  chunk_text(text, chunk_size=800, overlap=150)
3. Attach metadata (source name, category, type) to each chunk
4. Try OpenAI embeddings first (if API key exists)
5. Fall back to free local embeddings (sentence-transformers all-MiniLM-L6-v2)
6. Store in ChromaDB via vector_database.add_documents()
```

**Chunking with overlap (key concept):**
```
Original text: [AAAA BBBB CCCC DDDD EEEE]
Chunk 1:       [AAAA BBBB CCCC]
Chunk 2:              [BBBB CCCC DDDD]   ← overlap ensures no info is cut off
Chunk 3:                     [CCCC DDDD EEEE]
```

**Per-file chunk sizes:**
| File | chunk_size | overlap | Why different? |
|---|---|---|---|
| `india_drone_rules.txt` | 800 | 150 | Rules are detailed, need larger chunks |
| `drone_use_cases.txt` | 600 | 100 | Moderate detail |
| `drone_benefits.txt` | 600 | 100 | Moderate detail |
| `drone_drawbacks.txt` | 600 | 100 | Moderate detail |
| `drone_business_scope.txt` | 700 | 150 | Business data needs context |

**Manual knowledge** — 3 hardcoded facts also get ingested (DGCA overview, pilot categories, no-fly zones summary) as a safety net.

---

### 📄 `vector_database.py` — The Memory Store

**What it does:** Wraps ChromaDB to provide a clean API for storing and retrieving vectorized documents.

**Key design: Singleton Pattern**
```python
vector_db = None  # global variable
def get_vector_db() -> VectorDatabaseService:
    global vector_db
    if vector_db is None:       # Only create ONE instance
        vector_db = VectorDatabaseService()
    return vector_db            # Always return the same instance
```
> This prevents creating multiple database connections — one connection shared across the entire application.

**Embedding model used:** `all-MiniLM-L6-v2` (a 22MB sentence-transformer that runs **locally for free** — no API calls needed)

**Query flow with threading timeout:**
```python
# Query runs in a separate thread with 30-second timeout
query_thread = threading.Thread(target=run_query, daemon=True)
query_thread.start()
status, result = result_queue.get(timeout=30)  # won't hang forever
```

**ChromaDB collection settings:**
```python
collection name: "drone_intelligence"
anonymized_telemetry: False   # No data sent to Chroma servers
allow_reset: True             # Can clear and rebuild
```

---

### 📄 `rag_service.py` — The Answer Engine

**What it does:** Takes a user question, retrieves relevant text chunks, builds a prompt, calls Google Gemini, returns the answer.

**Full RAG pipeline:**
```
User Question
    ↓
[Fast Path Check] → Is it a greeting? → Return instant reply (no AI call)
    ↓
Step 1: retrieve_context(query, n_results=5)
    → Vectorize question using local embeddings
    → Search ChromaDB for 5 most similar chunks
    ↓
Step 2: build_prompt(query, context_docs, metadatas)
    → Format: "You are an expert... [Context chunks] ... User Question: ..."
    ↓
Step 3: model.generate_content(prompt, timeout=15)
    → Call Gemini 2.0 Flash with 15-second timeout
    ↓
[Fallback Chain]:
    If Gemini fails → _generate_context_based_answer() (paste raw chunks)
    If no context  → _get_fallback_response() (keyword-based hardcoded answers)
    ↓
Return: { answer, sources, context_used, model }
```

**Prompt structure built in `build_prompt()`:**
```
"You are an expert drone intelligence assistant for India..."
"**Context from Knowledge Base:**"
  [Source 1: Indian Drone Rules | Category: Regulations]
  <chunk text>
  [Source 2: Drone Benefits | Category: Benefits]
  <chunk text>
"**User Question:** <user's question>"
"**Instructions:** Provide accurate answers... cite regulations... professional tone..."
"**Answer:**"
```

**LLM Configuration:**
| Setting | Value | Why |
|---|---|---|
| Model | `gemini-2.0-flash-exp` | Fast, cheap, capable |
| Temperature | `0.7` | Balanced creativity/accuracy |
| Max tokens | `1500` | ~1000-word response limit |
| Timeout | `15 seconds` | Prevents hanging requests |

---

## 3. 💡 IMPORTANT CONCEPTS

### 🔵 RAG (Retrieval-Augmented Generation)
Combines **information retrieval** (search) with **text generation** (AI). The model generates answers *grounded* in your data — not hallucinated from training data.

### 🔵 Sentence Transformers (`all-MiniLM-L6-v2`)
A free, local ML model that converts text into 384-dimensional vectors. "MiniLM" = Mini Language Model, "L6" = 6 layers, "v2" = version 2. It's optimized for **semantic similarity** at very low compute cost.

### 🔵 Chunking with Overlap
Splitting documents into smaller pieces with a shared "border zone." The overlap ensures that information spanning two natural sections doesn't get lost at chunk boundaries.

### 🔵 Singleton Pattern
A design pattern ensuring only ONE instance of an object exists. Here used for both `vector_db` and `rag_service` — so the heavy model loading happens only ONCE at startup.

### 🔵 Embedding Fallback Chain
```
Try: OpenAI text-embedding-3-small (paid, high quality)
  ↓ fails (no key / quota)
Try: local sentence-transformer all-MiniLM-L6-v2 (free, good quality)
  ↓ fails (import error)
Error: "No embedding function available"
```

### 🔵 Context Window Management
The prompt sent to Gemini includes only the **top 5** retrieved chunks (not all 74 documents). This keeps the prompt within Gemini's context window and ensures relevance.

### 🔵 Temperature in LLMs
- `0.0` = Deterministic, exact same answer every time
- `0.7` = Slightly creative, natural language variation
- `1.0` = Very creative/random

---

## 4. ❓ INTERVIEW QUESTIONS FROM THIS CODE

### Beginner Level

**Q1: What does `ingest_data.py` do and when does it run?**
> A: It reads the 5 `.txt` files from `data/raw/`, splits each into overlapping chunks, converts them to vector embeddings, and stores them in ChromaDB. It runs automatically at server startup (triggered by `api/main.py`) if the ChromaDB database is empty. It can also be manually triggered via the `/api/chat/ingest` endpoint.

**Q2: What is `all-MiniLM-L6-v2` and why is it used?**
> A: It's a pre-trained sentence transformer model that converts text into numerical vectors (embeddings). It's used because it runs **completely locally for free** — no API key needed. It's fast, lightweight (~22MB), and produces good quality embeddings for semantic search.

**Q3: What happens if the Gemini API key is missing?**
> A: The system falls back gracefully. In `rag_service.py`, `self.model = None` is set. The `generate_response()` method then uses `_generate_context_based_answer()` — which still retrieves relevant chunks from ChromaDB but instead of calling Gemini, it directly pastes the raw chunk text as the answer. Users get relevant information, just not AI-formatted.

---

### Intermediate Level

**Q4: Why does `chunk_text()` use overlapping chunks instead of simple splits?**
> A: Simple splits can cut sentences mid-thought, losing context at boundaries. Overlapping ensures that if a regulation spans two chunks, both chunks contain enough context to be useful. For example with `chunk_size=800, overlap=150`, the last 150 characters of chunk 1 become the first 150 characters of chunk 2.

**Q5: Explain the threading in `vector_database.py`'s `query()` method.**
> A: ChromaDB queries can occasionally hang indefinitely. The code wraps the query in a `threading.Thread` and uses a `queue.Queue` with a 30-second `get(timeout=30)`. If the query doesn't complete in 30 seconds, the thread is abandoned (it's a daemon thread — auto-killed when main program exits) and an empty result is returned. This prevents the API from hanging forever.

**Q6: What is the Singleton pattern and why is it used for both `vector_db` and `rag_service`?**
> A: A Singleton ensures only one instance of an object exists globally. Loading the sentence-transformer model and creating a ChromaDB connection are expensive operations (several seconds each). If each API request created new instances, the system would be extremely slow. The `global` variable + `if None` check ensures initialization happens once and the same instance is reused for all requests.

**Q7: The `build_prompt()` includes both `source` and `category` in context. Why?**
> A: Source (e.g., "Indian Drone Rules 2021") helps Gemini cite where the information comes from, making answers more trustworthy. Category (e.g., "Regulations" vs "Benefits") helps Gemini understand the nature of the context and give appropriately framed answers — e.g., treating legal content differently from informational content.

---

### Advanced Level

**Q8: What are the trade-offs between OpenAI embeddings (`text-embedding-3-small`) vs local `all-MiniLM-L6-v2`?**
> | Factor | OpenAI | all-MiniLM-L6-v2 |
> |---|---|---|
> | Cost | Paid ($0.02/1M tokens) | Free |
> | Vector dims | 1536 | 384 |
> | Quality | Higher (semantic nuance) | Good (sufficient for domain) |
> | Speed | Network latency | Local, instant |
> | Privacy | Data sent to OpenAI | Stays on your machine |
> | Consistency | Must use same model for query+docs | Auto-matched in ChromaDB |
> 
> For a drone knowledge base, `all-MiniLM-L6-v2` is sufficient and costs nothing.

**Q9: The `generate_response()` has a "fast path" for greetings. Is this a good design?**
> A: It's a pragmatic optimization. Greetings like "hi" don't need vector search or an LLM call — wasting time and API quota. However, the limitation is the fixed greeting list: `["hi", "hello", "hey", "hii", "hai", "helo", "hola"]`. A better approach would be a lightweight intent classifier. The current design is brittle — "hello there" wouldn't be caught and would go through the full RAG pipeline unnecessarily.

**Q10: How would you add conversation history / multi-turn chat to the current system?**
> A: The `ChatRequest` model already has a `conversation_history` field, but `rag_service.py` ignores it. To implement: (1) Append previous Q&A pairs to the `build_prompt()` context section. (2) Optionally re-rank retrieved chunks based on the full conversation, not just the last question. (3) Implement "query condensation" — use the LLM to rewrite the current question using conversation history before vectorizing it (e.g., "it" in "What are its rules?" becomes "drone spraying regulations").

---

## 5. 🚀 POSSIBLE IMPROVEMENTS

| Priority | Issue | Fix |
|---|---|---|
| 🔴 Critical | `conversation_history` field exists but is completely ignored | Implement multi-turn conversation context in `build_prompt()` |
| 🔴 Critical | `vector_db_docs: 74` is hardcoded in `chat.py` health check | Call actual `get_collection_stats()` dynamically |
| 🔴 Critical | `upload.py` calls `vector_db.count()` which doesn't exist | Fix to `vector_db.get_collection_stats()["total_documents"]` |
| 🟡 Important | No incremental ingestion — re-ingests everything if DB is cleared | Track ingested file hashes to skip unchanged files |
| 🟡 Important | Single collection for all document types | Separate collections per category (Regulations, Benefits, Business) for filtered search |
| 🟡 Important | Temperature hardcoded at 0.7 | Make it dynamic per query type (lower for regulatory, higher for creative) |
| 🟡 Important | Greeting list is fragile keyword matching | Replace with a lightweight intent classifier |
| 🟢 Nice to have | No streaming responses | Implement `stream=True` for Gemini to show answers word-by-word |
| 🟢 Nice to have | Context chunks not re-ranked | Add cross-encoder re-ranking for better relevance |
| 🟢 Nice to have | No query caching | Cache frequently asked questions to reduce latency |

---

## 6. 🧒 EASY EXPLANATION FOR BEGINNERS

**Think of the `rag/` folder as a Smart Study Tutor.**

---

### 📚 `ingest_data.py` = The Tutor Preparing Study Notes
> Before teaching you, the tutor reads all the textbooks (`.txt` files), highlights important sections, and makes flashcards. Each flashcard has a small piece of information + a label ("This is from the Rules textbook, Legal category"). These flashcards are stored in a special filing cabinet (ChromaDB).

---

### 🗄️ `vector_database.py` = The Magic Filing Cabinet
> This isn't a regular alphabetical filing cabinet. It's a **magic one** — when you describe what you're looking for, it finds the most *similar-meaning* cards, not just exact word matches. So "DGCA rules" would also find cards about "regulations" and "permits" even if those words aren't in your search.

---

### 🤖 `rag_service.py` = The Tutor Answering Your Questions
> You ask: *"What documents do I need to fly a drone commercially?"*
> 
> The tutor:
> 1. Checks — "Is this a greeting? No."
> 2. Goes to the filing cabinet and pulls out the 5 most relevant flashcards
> 3. Reads those cards + your question and thinks of a proper answer
> 4. If the AI phone (Gemini) works → calls Gemini for a polished answer
> 5. If Gemini is unavailable → reads the flashcards out loud directly
> 6. If no relevant cards found → gives a generic helpful response

---

### 🔄 The Magic Number Trick (Embeddings Explained Simply)

> Text → Numbers: `"drone registration"` → `[0.23, -0.45, 0.87, 0.12, ...]` (384 numbers)  
> Text → Numbers: `"UIN for drones"` → `[0.21, -0.43, 0.85, 0.14, ...]` (very similar!)  
> Text → Numbers: `"pizza recipe"` → `[0.91, 0.33, -0.72, 0.55, ...]` (very different!)
>
> Similar *meanings* → similar *numbers* → found by the magic filing cabinet ✨

---

> 📍 **Files referenced:**
> - [ingest_data.py](file:///e:/Drone-Intelligence-System-main/rag/ingest_data.py)
> - [rag_service.py](file:///e:/Drone-Intelligence-System-main/rag/rag_service.py)
> - [vector_database.py](file:///e:/Drone-Intelligence-System-main/rag/vector_database.py)
