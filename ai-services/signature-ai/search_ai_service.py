from fastapi import FastAPI
from pydantic import BaseModel
import uvicorn

app = FastAPI(title="AI Semantic Search Service")

# Request + Response models
class SearchRequest(BaseModel):
    query: str

class SearchItem(BaseModel):
    documentId: str
    score: float

class SearchResult(BaseModel):
    results: list[SearchItem]

@app.post("/api/ai/search", response_model=SearchResult)
async def search_documents(request: SearchRequest):
    """
    Simulated semantic search.
    In real-world: use embeddings (e.g., SentenceTransformers, OpenAI embeddings),
    store vectors in FAISS/Weaviate/Pinecone, and run similarity search.
    """

    query = request.query.lower()

    # Fake results for now
    results = [
        SearchItem(documentId="doc123", score=0.87),
        SearchItem(documentId="doc456", score=0.75),
        SearchItem(documentId="doc789", score=0.62),
    ]

    return SearchResult(results=results)

if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=5005)
