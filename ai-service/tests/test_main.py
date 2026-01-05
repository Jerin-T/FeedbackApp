import pytest
from fastapi.testclient import TestClient
from app.main import app
import os

client = TestClient(app)

def test_health_check():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json() == {"status": "UP"}

def test_analyze_endpoint_missing_field():
    response = client.post(
        "/analyze",
        json={"type": "log", "language": "java"}, # Missing content
        headers={"X-INTERNAL-KEY": "test-secret-key"}
    )
    assert response.status_code == 422

def test_analyze_success_heuristic(monkeypatch):
    monkeypatch.setenv("INTERNAL_KEY", "test-secret-key")
    
    # Text that triggers the DIVIDE_BY_ZERO heuristic
    content = "java.lang.ArithmeticException: / by zero"
    
    response = client.post(
        "/analyze",
        json={"content": content, "type": "code"},
        headers={"X-Internal-Key": "test-secret-key"}
    )
    
    assert response.status_code == 200
    data = response.json()
    assert data["issue"] == "DIVIDE_BY_ZERO"
    assert "severity" in data
    assert data["method"] == "heuristic_rule"

def test_analyze_missing_header():
    response = client.post(
        "/analyze",
        json={"content": "test", "type": "code"}
    )
    # FastAPI returns 422 for missing required header if strictly defined, 
    # but here it's Header(...) so it's required.
    assert response.status_code == 422
