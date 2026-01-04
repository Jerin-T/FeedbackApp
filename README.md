# FeedbackApp - AI Powered Code Analyzer

FeedbackApp is a modern, privacy-focused code analysis platform that combines standard compilation checks with a local Large Language Model (DeepSeek Coder) to provide instant, actionable feedback.

## 🚀 Key Features

*   **Privacy First**: Runs entirely locally using a quantized LLM (DeepSeek Coder 1.3B). No code leaves your machine.
*   **Dual-Layer Analysis**:
    *   **Layer 1 (Instant)**: Java Compiler checks syntax; Heuristics engine checks common logic errors (e.g., Division by Zero) in < 1ms.
    *   **Layer 2 (Deep)**: Uses the LLM to explain runtime errors and suggest fixes.
*   **Modern UI**: Built with React + Tailwind v4, featuring a dark "IDE-like" interface with glassmorphism.
*   **Smart Corrections**: Provides structured suggestions and specific code fixes for logic errors.

## 🏗️ Architecture

```mermaid
graph TD
    User[User] -->|Interacts| Frontend[Frontend (React/Vite)]
    Frontend -->|POST /api/analyze| Backend[Backend (Spring Boot)]
    
    subgraph "Backend Services"
        Backend -->|1. Validate Syntax| JavaCompiler[System Java Compiler]
        Backend -->|2. Request Analysis| AIService[AI Service (FastAPI)]
    end
    
    subgraph "AI Core"
        AIService -->|Regex| Heuristics[Heuristics Engine]
        AIService -->|Inference| LocalLLM[DeepSeek LLM (llama.cpp)]
    end
```

### 🧵 Request Flow
```mermaid
sequenceDiagram
    participant U as User
    participant F as Frontend
    participant B as Backend
    participant C as Compiler
    participant AI as AI Service
    
    U->>F: Enters Code & Clicks Analyze
    F->>B: POST /api/analyze
    B->>C: Compile Code
    
    alt Syntax Error
        C-->>B: Compilation Failed
        B-->>F: Return Syntax Errors
        F-->>U: Show Red Error Box
    else Compilation Success
        C-->>B: Class Files Generated
        B->>AI: POST /analyze (Code/Logs)
        AI->>AI: Check Heuristics (Regex)
        
        alt Heuristic Match
            AI-->>B: Return Instant Fix
        else Complex Issue
            AI->>AI: Run DeepSeek Model
            AI-->>B: Return AI Explanation
        end
        
        B-->>F: Return Analysis Result
        F-->>U: Show Root Cause & Explanation
    end
```


## 🛠️ Prerequisites

*   **Java**: JDK 17 or higher.
*   **Node.js**: v18 or higher.
*   **Python**: v3.12 (Recommended for `llama-cpp-python` compatibility on Windows).
*   **Maven**: For building the backend.

## 🏁 Quick Start Guide

### 1. Setup AI Service (The Brain)
This service must be running first.
```bash
cd ai-service
pip install -r requirements.txt
python app/ml/downloader.py  # Downloads the ~1GB model
python -m uvicorn app.main:app --reload --port 8000
```
*Verify: http://localhost:8000/docs*

### 2. Setup Backend (The Orchestrator)
In a new terminal:
```bash
cd backend
mvn spring-boot:run
```
*Verify: http://localhost:8080*

### 3. Setup Frontend (The Interface)
In a new terminal:
```bash
cd frontend
npm install
npm run dev
```
*Access App: http://localhost:5173*

## 📦 Project Structure

*   `/frontend`: React application (Vite + Tailwind v4).
*   `/backend`: Spring Boot application (Java).
*   `/ai-service`: Python FastAPI application (ML/Heuristics).

## 🔮 Future Roadmap

We have ambitious plans to scale FeedbackApp into a production-grade platform:

### 1. Scalability & Performance
*   **Asynchronous Processing**: Implement a message queue (e.g., RabbitMQ) to decouple analysis requests.
*   **Response Caching**: Use **Redis** to cache analysis results for identical code snippets, instantly returning results for common errors.
*   **Streaming Responses**: Stream AI explanations in real-time to the frontend for a snappier user experience.

### 2. AI & Accuracy
*   **RAG (Retrieval-Augmented Generation)**: Integrate a vector database to fetch relevant documentation and StackOverflow solutions to augment the LLM's context.
*   **Fine-tuning**: Fine-tune the DeepSeek model specifically on Java syntax error datasets.

### 3. Security & Robustness
*   **Sandboxed Execution**: Run compiling jobs inside isolated **Docker containers** or micro-VMs (Firecracker) to prevent malicious code execution.
*   **Rate Limiting**: Implement token bucket algorithms (e.g., Bucket4j) to prevent API abuse.

### 4. User Experience
*   **Analysis History**: Persist user sessions and past analyses using a database (PostgreSQL).
*   **Diff View**: Visualize code fixes with a side-by-side diff comparison instead of a simple code block.

### 5. Infrastructure
*   **Docker Compose**: Simplify orchestration with a single-command startup for all services.
*   **CI/CD**: Automated testing and deployment pipelines via GitHub Actions.
