from fastapi import FastAPI, Header, HTTPException
from app.schemas import AnalysisRequest
from app.ml.inference import analyze_text
import os
import logging
from dotenv import load_dotenv

# Load environment variables from .env file
load_dotenv()

# Configure logging
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

app = FastAPI()

INTERNAL_KEY = os.getenv("INTERNAL_KEY")

@app.get("/health")
def health():
    logger.info("Health check requested.")
    return {"status": "UP"}

@app.post("/analyze")
def analyze(
        req: AnalysisRequest,
        x_internal_key: str = Header(...)
):
    if x_internal_key != INTERNAL_KEY:
        logger.warning(f"Forbidden access attempt with key: {x_internal_key}")
        raise HTTPException(status_code=403, detail="Forbidden")

    logger.info(f"Analyzing content of type: {req.type}, language: {req.language}")
    return analyze_text(req.content, req.language)