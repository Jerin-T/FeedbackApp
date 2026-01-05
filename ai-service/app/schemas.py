
from pydantic import BaseModel
from typing import Dict

class PredictionRequest(BaseModel):
    features: Dict[str, float]

class PredictionResponse(BaseModel):
    prediction: float

class AnalysisRequest(BaseModel):
    content: str
    type: str
    language: str = "java"