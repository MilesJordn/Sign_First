from fastapi import FastAPI
from pydantic import BaseModel
import uvicorn
import random

app = FastAPI(title="AI Fraud Detection Service")

# Request + Response models
class FraudCheckRequest(BaseModel):
    userId: str
    action: str
    timestamp: str
    ipAddress: str

class FraudCheckResult(BaseModel):
    suspicious: bool
    reason: str

@app.post("/api/ai/fraud/check", response_model=FraudCheckResult)
async def check_fraud(request: FraudCheckRequest):
    """
    Simulated fraud detection.
    In real-world: use anomaly detection, behavioral patterns, IP geolocation.
    """

    # Fake logic for now
    suspicious = False
    reason = "No suspicious activity detected."

    if "login" in request.action.lower() and random.random() < 0.3:
        suspicious = True
        reason = "Unusual login attempt pattern detected."

    elif "sign" in request.action.lower() and request.ipAddress.startswith("192.168") is False:
        suspicious = True
        reason = f"Document signing attempt from unusual IP: {request.ipAddress}"

    return FraudCheckResult(suspicious=suspicious, reason=reason)

if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=5004)
