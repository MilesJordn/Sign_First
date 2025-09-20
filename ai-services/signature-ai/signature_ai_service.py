from fastapi import FastAPI, UploadFile, Form
from pydantic import BaseModel
import uvicorn
import random

app = FastAPI(title="AI Signature Verification Service")

# Response model
class SignatureVerificationResult(BaseModel):
    match: bool
    confidence: float

@app.post("/api/ai/signature/verify", response_model=SignatureVerificationResult)
async def verify_signature(userId: str = Form(...), signatureFile: UploadFile = None):
    """
    Simulated signature verification.
    In real-world: load CNN/Siamese model, preprocess image, compare with stored reference.
    """

    # For now, simulate AI decision
    confidence = round(random.uniform(0.7, 0.99), 2)
    match = confidence > 0.85

    return SignatureVerificationResult(match=match, confidence=confidence)


if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=5001)
