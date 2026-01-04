# FeedbackApp AI Service

A FastAPI-based microservice that uses a local LLM (DeepSeek Coder) and heuristic rules to analyze code and error logs.

## Features
- **Local LLM**: Uses `deepseek-coder-1.3b-instruct` via `llama-cpp-python` for offline, privacy-focused analysis.
- **Heuristic Engine**: Instantly detects common issues like "Division by Zero" using regex patterns (0.001s latency).
- **Smart Suggestions**: Provides text-based actionable advice and specific code snippets for common heuristic errors (e.g., "Division by Zero").
- **Detailed Explanations**: Provides root causes and actionable suggestions.

## Tech Stack
- **Framework**: FastAPI
- **Inference**: `llama-cpp-python` (GGUF format)
- **Model**: DeepSeek Coder 1.3B (Quantized)

## Prerequisites
- **Python 3.12** (Critical: `llama-cpp-python` wheels are often pre-built for 3.12 on Windows. Older versions may require Visual Studio Build Tools).
- **RAM**: ~2GB for the 1.3B quantized model.

## Installation & Running

1. **Install Dependencies**:
   It is recommended to use a virtual environment or your global Python 3.12 installation.
   ```bash
   pip install -r requirements.txt
   ```
   *Note: If `llama-cpp-python` fails to install, ensure you have Python 3.12 or install the C++ Build Tools.*

2. **Download the Model**:
   Run the downloader script to fetch the GGUF model:
   ```bash
   python app/ml/downloader.py
   ```

3. **Run the Service**:
   ```bash
   python -m uvicorn app.main:app --reload --port 8000
   ```

The service will be available at `http://localhost:8000`.
