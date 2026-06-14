from fastapi import FastAPI, HTTPException, UploadFile, File, Form
from pydantic import BaseModel
from typing import List, Dict, Any, Optional
import os
import sys

# Ensure project root is in python path
sys.path.append(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from rag.rag_service import get_rag_service
from rag.vector_database import get_vector_db
from rag.ingest_data import ingest_drone_knowledge

app = FastAPI(title="Drone Intelligence RAG Helper Service")

class ChatRequest(BaseModel):
    message: str

@app.post("/chat/message")
def chat_message(request: ChatRequest):
    try:
        rag_service = get_rag_service()
        response = rag_service.generate_response(request.message)
        return response
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@app.get("/chat/health")
def chat_health():
    try:
        rag_service = get_rag_service()
        vector_db = get_vector_db()
        stats = vector_db.get_collection_stats()
        return {
            "status": "healthy",
            "vector_db_docs": stats.get("total_documents", 0),
            "gemini_configured": rag_service.model is not None
        }
    except Exception as e:
        return {
            "status": f"error: {str(e)}",
            "vector_db_docs": 0,
            "gemini_configured": False
        }

@app.post("/chat/ingest")
def trigger_ingestion():
    try:
        ingest_drone_knowledge()
        vector_db = get_vector_db()
        stats = vector_db.get_collection_stats()
        return {
            "status": "success",
            "message": "Data ingestion completed",
            "total_documents": stats.get("total_documents", 0)
        }
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@app.post("/upload/document")
def upload_document(
    content: str = Form(...),
    filename: str = Form(...),
    original_filename: str = Form(...),
    timestamp: str = Form(...)
):
    try:
        vector_db = get_vector_db()
        vector_db.add_documents(
            documents=[content],
            metadatas=[{
                'source': filename,
                'upload_date': timestamp,
                'original_filename': original_filename
            }],
            ids=[f"uploaded_{timestamp}_{original_filename}"]
        )
        return {"success": True, "count": vector_db.count()}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

@app.get("/upload/count")
def get_upload_count():
    try:
        vector_db = get_vector_db()
        return {"count": vector_db.count()}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))

if __name__ == "__main__":
    import uvicorn
    # Expose RAG service on port 8001
    uvicorn.run(app, host="0.0.0.0", port=8001)
