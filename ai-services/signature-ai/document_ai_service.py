from fastapi import FastAPI, UploadFile
from pydantic import BaseModel
import uvicorn
import random

app = FastAPI(title="AI Document Analysis Service")

# Response model
class DocumentAIResult(BaseModel):
    text: str
    summary: str
    entities: list[str]
    fraud_score: float

@app.post("/api/ai/document/analyze", response_model=DocumentAIResult)
async def analyze_document(documentFile: UploadFile):
    """
    Simulated document analysis.
    In real-world: use OCR (Tesseract/PaddleOCR) + LLM summarization + NER.
    """

    # Fake AI results
    text = "This is an example extracted text from the document."
    summary = "This is a summary of the document."
    entities = ["Contract", "John Doe", "2025-09-09"]
    fraud_score = round(random.uniform(0.0, 0.5), 2)

    return DocumentAIResult(
        text=text,
        summary=summary,
        entities=entities,
        fraud_score=fraud_score
    )

if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=5002)
