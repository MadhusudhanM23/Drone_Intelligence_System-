# 📁 `data/` Folder — Complete Guide

> Part of the **Drone Intelligence System** project

---

## 🗂️ Folder Structure at a Glance

```
data/
├── raw/                    ← Original knowledge text files (feeds the AI/RAG brain)
│   ├── drone_benefits.txt
│   ├── drone_business_scope.txt
│   ├── drone_drawbacks.txt
│   ├── drone_use_cases.txt
│   └── india_drone_rules.txt
│
├── processed/              ← Cleaned, structured CSV data (used by API routes)
│   ├── companies.csv
│   ├── drones.csv
│   ├── regulations.csv
│   └── roi_scenarios.csv
│
├── synthetic/              ← AI-generated realistic sample data (for demo/testing)
│   ├── business_scenarios.csv
│   └── flight_data.csv
│
├── chromadb/               ← Vector database storage (auto-generated, do NOT edit)
│   ├── chroma.sqlite3
│   └── b06c76cd-.../
│
└── uploaded_documents/     ← Files uploaded by users at runtime (timestamped)
    └── 20260208_*.txt
```

---

## 1. 🎯 PURPOSE

The `data/` folder is the **knowledge and storage backbone** of the entire system.
It serves **three distinct jobs**:

| Sub-folder | Job | Who Uses It |
|---|---|---|
| `raw/` | Feeds the AI chatbot (RAG) with domain knowledge | `rag/ingest_data.py` |
| `processed/` | Provides structured data for API responses | All API routes |
| `synthetic/` | Realistic demo data for dashboards & testing | Frontend, analytics |
| `chromadb/` | Stores AI vector embeddings permanently | `rag/vector_database.py` |
| `uploaded_documents/` | Holds user-uploaded files at runtime | Upload route + RAG |

**In short:** Without the `data/` folder, the chatbot has no knowledge, the dashboard has no numbers, and the ROI calculator has nothing to calculate.

---

## 2. ⚙️ LOGIC — How Each Sub-folder Works

### 📂 `raw/` — The AI's Knowledge Base

These are plain text files written in human-friendly language.

**Flow:**
```
raw/*.txt  →  rag/ingest_data.py  →  ChromaDB vectors  →  AI chatbot answers
```

1. On startup (`api/main.py`), the system checks if ChromaDB is empty
2. If empty → it reads ALL `.txt` files from `raw/`
3. Splits each file into chunks (e.g., 500 characters with overlap)
4. Converts each chunk into a **vector embedding** (a list of numbers representing meaning)
5. Stores vectors in `chromadb/`
6. When a user asks a question → the question is also vectorized → closest matching chunks are retrieved → sent to the LLM (OpenAI) as context

**What each file contains:**

| File | Content |
|---|---|
| `drone_benefits.txt` | 12 categories of benefits (cost, safety, environment, business ROI, etc.) |
| `drone_drawbacks.txt` | 13 categories of challenges (battery limits, regulations, costs, etc.) |
| `drone_use_cases.txt` | 12 industry use cases (agriculture, inspection, delivery, media, etc.) |
| `drone_business_scope.txt` | Business models, startup costs, revenue, market sizes for 12 sectors |
| `india_drone_rules.txt` | DGCA Drone Rules 2021 — registration, zones, licensing, penalties |

---

### 📂 `processed/` — Structured API Data

These CSV files feed the **REST API routes** (not the AI). Data is read directly and returned as JSON.

| File | Used By | Purpose |
|---|---|---|
| `drones.csv` | `/api/drones` route | Returns list of drone models, prices, specs |
| `regulations.csv` | `/api/regulations` route | Returns DGCA rules and penalty amounts |
| `roi_scenarios.csv` | `/api/roi` route | 40 pre-calculated business ROI scenarios |
| `companies.csv` | `/api/drones` route | Indian drone company info |

**`roi_scenarios.csv` columns explained:**
```
use_case           → What the drone business does
initial_investment → How much money to start (INR)
monthly_revenue    → Expected earnings per month
monthly_cost       → Running costs per month
monthly_profit     → Revenue - Cost
roi_percentage     → (yearly_profit / investment) × 100
break_even_months  → When you recover your investment
business_viability → Excellent / Good / Moderate / Risky
```

---

### 📂 `synthetic/` — Realistic Demo Data

These are **AI-generated fake-but-realistic** records used to make the dashboard feel real.

**`flight_data.csv`** — 50 drone flight records with:
- Flight ID, drone model, date, location (Indian cities)
- Duration, distance, battery used, payload weight
- Weather condition, altitude, speed, mission type
- Pilot name, success/failure status

**`business_scenarios.csv`** — 30 Indian drone businesses with:
- Company name, industry, city
- Investment, revenue, costs, profits
- Total flights flown, success rate, customer rating

> **Why synthetic?** — Real companies don't share their data publicly. Synthetic data lets you build and test a realistic dashboard without privacy issues.

---

### 📂 `chromadb/` — Vector Database (Auto-Generated)

This folder is **automatically created and managed** by the system. You should never manually edit it.

- `chroma.sqlite3` — SQLite database storing all vector embeddings
- The GUID folder — Binary vector index files (HNSW algorithm for fast similarity search)

> **Delete this folder** if you want to force a fresh re-ingestion of knowledge from `raw/`.

---

### 📂 `uploaded_documents/` — Runtime User Uploads

When a user uploads a document through the dashboard, it is:
1. Saved here with a timestamp prefix (e.g., `20260208_172101_filename.txt`)
2. Processed and added to ChromaDB as new knowledge
3. The chatbot can immediately answer questions about it

---

## 3. 💡 IMPORTANT CONCEPTS

### 🔵 RAG (Retrieval-Augmented Generation)
The chatbot doesn't just use OpenAI blindly. It first **searches your own data** (`raw/` files) for relevant chunks, then passes those chunks to OpenAI as context. This makes answers more accurate and domain-specific.

```
User Question → Vectorize Question → Search ChromaDB → 
Get Top 3–5 Chunks → Send to OpenAI with chunks → Answer
```

### 🔵 Vector Embeddings
Text is converted into arrays of numbers (e.g., 1536 numbers for OpenAI embeddings). Similar meanings produce similar numbers — allowing **semantic search** (find meaning, not just keywords).

### 🔵 Chunking
Long text files are broken into small pieces (~500 chars). This ensures the AI doesn't get overwhelmed and each chunk has focused, relevant information.

### 🔵 Structured vs Unstructured Data
- `raw/` = **Unstructured** (plain text, natural language) → used for AI
- `processed/` + `synthetic/` = **Structured** (CSV with columns/rows) → used for direct API queries

### 🔵 Synthetic Data
Manually crafted or AI-generated data that mimics real-world patterns. Used when:
- Real data is unavailable
- Testing without privacy concerns
- Demonstrating a product to investors

### 🔵 Airspace Zones (from `india_drone_rules.txt`)
| Zone | Color | Permission Needed |
|---|---|---|
| Green | ✅ | No permission (up to 400 ft) |
| Yellow | 🟡 | Permission within 24 hours |
| Red | 🔴 | Completely prohibited |

### 🔵 ROI Formula Used
```
ROI % = (Yearly Profit / Initial Investment) × 100
Break-even = Initial Investment / Monthly Profit
```

---

## 4. ❓ INTERVIEW QUESTIONS FROM THIS CODE

### Beginner Level

**Q1: What is the `raw/` folder used for in this project?**
> A: It contains plain text knowledge files about drones (benefits, rules, use cases). These files are ingested into a vector database to power the AI chatbot. The chatbot searches them to find relevant answers to user questions.

**Q2: Why are there separate `processed/` and `synthetic/` folders?**
> A: `processed/` contains clean, structured CSV data that directly feeds the API endpoints (like the drone list or regulations). `synthetic/` contains AI-generated realistic data used for demo purposes — like fake flight records and business scenarios that make the dashboard look real without using private real-world data.

**Q3: What happens when you delete the `chromadb/` folder?**
> A: On the next server startup, the system detects the empty database and automatically re-ingests all files from `raw/` to rebuild the vector database from scratch.

---

### Intermediate Level

**Q4: Explain the difference between structured and unstructured data in this project.**
> A: Structured data (CSVs in `processed/` and `synthetic/`) has defined columns and rows — easy for APIs to query. Unstructured data (`.txt` files in `raw/`) is natural language text — it needs NLP processing (chunking + vectorization) before the AI can use it.

**Q5: Why are files in `uploaded_documents/` given timestamp prefixes?**
> A: To avoid filename conflicts. If two users upload a file named `report.pdf`, the timestamps (`20260208_172101_` vs `20260208_172119_`) ensure they're stored as separate files without overwriting each other.

**Q6: How does the `roi_scenarios.csv` differ from the `business_scenarios.csv`?**
> A: `roi_scenarios.csv` contains **theoretical templates** — pre-calculated ROI figures for 40 different business types (used for the ROI calculator). `business_scenarios.csv` contains **simulated actual businesses** with their own flight histories, success rates, and operational data (used for analytics dashboards).

**Q7: The `flight_data.csv` has a record showing `failed_battery`. What does this tell you about the data design?**
> A: The `success_status` column doesn't just store `completed` — it also captures failure reasons like `failed_battery`. This realistic failure inclusion makes synthetic data useful for testing error-handling and analytics that detect operational problems.

---

### Advanced Level

**Q8: Why does the system use ChromaDB instead of a regular SQL database for the knowledge base?**
> A: ChromaDB is a **vector database** — it stores embeddings (numerical representations of text meaning) and supports **semantic similarity search**. A regular SQL database can only do exact keyword matching. ChromaDB lets you ask "what are drone safety concerns?" and retrieve relevant text even if those exact words don't appear in the document.

**Q9: What is the risk of having only 3 rows in `drones.csv` and 2 rows in `companies.csv`?**
> A: These files are severely under-populated. Any API endpoint returning this data will give users a very limited, unrealistic dataset. In production, you'd need comprehensive data from all major Indian drone manufacturers and hundreds of drone models with full specifications.

**Q10: How would you scale the `raw/` knowledge ingestion if files grew to 10,000 pages?**
> A: You'd need: (1) async/parallel ingestion instead of synchronous, (2) incremental ingestion (only ingest new/changed files), (3) a file hash registry to track what's already ingested, (4) batched API calls to the embedding model to avoid rate limits, (5) a more robust vector DB like Pinecone or Weaviate with distributed storage.

---

## 5. 🚀 POSSIBLE IMPROVEMENTS

### 🔴 Critical (Must Fix)

| Issue | Fix |
|---|---|
| `drones.csv` only has 3 rows | Add 50+ drone models with full specs (weight, sensor types, range, certifications) |
| `companies.csv` only has 2 rows | Add all major Indian drone companies (ideaForge, Garuda, Throttle, Dhaksha, etc.) |
| No data validation | Add schema validation when loading CSVs (check for missing/invalid values) |
| `uploaded_documents/` has 8 empty test files | Clean up test artifacts before deployment |

### 🟡 Important (Should Add)

| Improvement | Why |
|---|---|
| Add `regulations/` sub-folder with state-wise rules | DGCA rules vary by state — one file isn't enough |
| Add a `models/` sub-folder with ML model weights | For AI-based flight anomaly detection |
| Add file versioning for `raw/` files | Track when knowledge was updated |
| Add `metadata.json` per raw file | Store author, source URL, last-updated date |
| Encrypt `uploaded_documents/` | Users may upload sensitive compliance docs |

### 🟢 Nice to Have

| Enhancement | Benefit |
|---|---|
| Convert `roi_scenarios.csv` to a database table | Enables real-time user-customized ROI calculations |
| Add multilingual raw files (Hindi) | DGCA content is available in Hindi — expand reach |
| Add `audio/video/` sub-folders | Store drone inspection recordings as evidence |
| Add automatic CSV backup script | Prevent data loss from accidental edits |

---

## 6. 🧒 EASY EXPLANATION FOR BEGINNERS

**Think of the `data/` folder like a school library with different sections.**

---

### 📚 `raw/` = The Reference Books
> These are like encyclopedias about drones — benefits, rules, business ideas, problems. The AI **reads** all these books before it can answer your questions. Without these books, the AI knows nothing about drones specifically.

---

### 📊 `processed/` = The School Registers
> These are neat, organized tables — like an attendance register or fee records. The website uses these to quickly show you a list of drones, their prices, or government rules. No AI involved — just direct lookup.

---

### 🎭 `synthetic/` = Practise Papers (Sample Papers)
> You know how your school gives you "sample question papers" before exams? They're not real exam papers — but they look real! Similarly, `synthetic/` data contains fake (but realistic) flight records and business data — used to practise and demonstrate how the system works.

---

### 🧠 `chromadb/` = The AI's Memory
> When the AI reads all those reference books, it creates a special "memory" — like a brain snapshot. This memory is stored in `chromadb/`. When you ask a question, the AI doesn't re-read all books; it searches its memory instead. **Much faster!**

---

### 📥 `uploaded_documents/` = The New Books You Bring
> If you bring a new book to the library, the librarian adds it to the collection. Similarly, when you upload a document on the website, it gets saved here and the AI learns from it immediately.

---

### 🔄 The Full Journey (Simplified)

```
You ask: "Is drone spraying legal in India?"
         ↓
System converts your question into numbers (vectors)
         ↓
Searches chromadb/ for similar number patterns
         ↓
Finds: india_drone_rules.txt → "Agricultural spraying is permitted"
         ↓
Sends that piece of text to OpenAI to form a proper answer
         ↓
You receive: "Yes, drone spraying is legal in India under DGCA Rules 2021..."
```

**That's RAG (Retrieval-Augmented Generation) in simple terms!**

---

> 📍 **Files referenced in this guide:**
> - [drone_benefits.txt](file:///e:/Drone-Intelligence-System-main/data/raw/drone_benefits.txt)
> - [drone_drawbacks.txt](file:///e:/Drone-Intelligence-System-main/data/raw/drone_drawbacks.txt)
> - [drone_use_cases.txt](file:///e:/Drone-Intelligence-System-main/data/raw/drone_use_cases.txt)
> - [drone_business_scope.txt](file:///e:/Drone-Intelligence-System-main/data/raw/drone_business_scope.txt)
> - [india_drone_rules.txt](file:///e:/Drone-Intelligence-System-main/data/raw/india_drone_rules.txt)
> - [drones.csv](file:///e:/Drone-Intelligence-System-main/data/processed/drones.csv)
> - [regulations.csv](file:///e:/Drone-Intelligence-System-main/data/processed/regulations.csv)
> - [roi_scenarios.csv](file:///e:/Drone-Intelligence-System-main/data/processed/roi_scenarios.csv)
> - [companies.csv](file:///e:/Drone-Intelligence-System-main/data/processed/companies.csv)
> - [flight_data.csv](file:///e:/Drone-Intelligence-System-main/data/synthetic/flight_data.csv)
> - [business_scenarios.csv](file:///e:/Drone-Intelligence-System-main/data/synthetic/business_scenarios.csv)
