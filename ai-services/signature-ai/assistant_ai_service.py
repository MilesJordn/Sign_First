from fastapi import FastAPI
from pydantic import BaseModel
import uvicorn

app = FastAPI(title="AI Assistant Service")

# Request + Response models
class ChatRequest(BaseModel):
    userId: str
    message: str

class AssistantReply(BaseModel):
    reply: str

@app.post("/api/ai/assistant/chat", response_model=AssistantReply)
async def chat_with_assistant(request: ChatRequest):
    """
    Simulated AI Assistant.
    In real-world: connect to OpenAI, HuggingFace, or RAG system.
    """

    user_message = request.message.lower()

    # Simple rules-based demo (replace with GPT/LLM later)
    if "sign" in user_message:
        reply = "To sign a document, go to Dashboard > Documents and click 'Sign'."
    elif "upload" in user_message:
        reply = "You can upload a document in the Documents section using the 'Upload' button."
    else:
        reply = "I'm here to help! Please ask me about signing or managing documents."

    return AssistantReply(reply=reply)

if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=5003)
