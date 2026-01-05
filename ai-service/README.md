# FeedbackApp - AI Service

This microservice handles the "intelligence" part of the platform. It runs a local LLM to analyze code errors and provides fixes.

## Tech Stack
*   **FastAPI**: For the HTTP API.
*   **Llama.cpp**: To run the LLM efficiently on consumer hardware (CPU/GPU).
*   **DeepSeek Coder**: The specific model model we use (1.3B parameter version).
*   **Python AST**: For fast syntax checking and security validation of Python code.

## Setup & Run

### Prerequisites
*   Python 3.12 (Highly recommended for Windows compatibility with `llama-cpp-python`).
*   Example: `python --version` should be `3.12.x`.

### Installation
1.  **Install Dependencies**:
    ```bash
    pip install -r requirements.txt
    ```
    *Troubleshooting*: If `llama-cpp-python` fails to install, you might need the "Desktop development with C++" workload installed in Visual Studio.

2.  **Download Model**:
    We use a downloader script to fetch the model file (`.gguf`) automatically.
    ```bash
    python app/ml/downloader.py
    ```

### Run
```bash
python -m uvicorn app.main:app --reload --port 8000
```
Documentation is available at `http://localhost:8000/docs`.
