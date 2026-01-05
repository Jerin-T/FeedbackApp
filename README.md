# FeedbackApp

A code analysis platform that catches errors before they break production. It combines standard compilation checks with a locally running LLM (DeepSeek Coder) to find syntax errors, potential bugs, and logic flaws in your Java and Python code.

## How It Works

1.  **Java Analysis**: We run the code through the standard Java compiler first. If that fails, the error log is sent to the local LLM to explain *why* it failed and how to fix it. If it compiles, we execute it safely.
2.  **Python Analysis**: We check the AST (Abstract Syntax Tree) for syntax errors and security risks (like `os.system`). If it's safe, we run it. If it crashes, the stack trace goes to the LLM for diagnosis.
3.  **Local & Private**: Everything runs on your machine. No code is sent to the cloud.

## Quick Start

You'll need three terminal windows to run the full stack (Microservices).

### 1. AI Service (The Intelligence)
This service hosts the LLM. It needs to be running first.
```bash
cd ai-service
pip install -r requirements.txt
python app/ml/downloader.py  # Downloads the model (~1GB)
python -m uvicorn app.main:app --reload --port 8000
```

### 2. Backend (The Engine)
Handles the API and Java compilation.
```bash
cd backend
mvn spring-boot:run
```

### 3. Frontend (The UI)
The web interface.
```bash
cd frontend
npm install
npm run dev
```
Open **http://localhost:5173** in your browser.

## Requirements
*   **Java 17+**
*   **Python 3.12+** (Required for `llama-cpp-python` on Windows)
*   **Node.js 18+**
*   **Maven**

## Project Structure
*   `frontend/`: React + Vite + Tailwind CSS.
*   `backend/`: Spring Boot (Java).
*   `ai-service/`: FastAPI (Python) + llama-cpp-python.
