# AI Service Testing Instructions

The AI service tests use `pytest` and `httpx` (for FastAPI testing).

## 1. Set Up Environment

Ensure you are in the `ai-service` directory and have your virtual environment active:

```bash
cd ai-service
# if you have venv:
# .\venv\Scripts\activate  (Windows)
# source venv/bin/activate (Linux/Mac)
```

## 2. Install Test Dependencies

```bash
pip install pytest httpx
```

## 3. Run Tests

To run the unit and integration tests:

```bash
pytest
```

To run with verbose output and see print statements:

```bash
pytest -v -s
```

## 4. Test Structure

- `tests/conftest.py`: Global fixtures and environment setup.
- `tests/test_inference.py`: Logic tests for heuristics and LLM response parsing.
- `tests/test_main.py`: Endpoint tests ensuring security and correct routing.
