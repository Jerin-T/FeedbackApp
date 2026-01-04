

FROM python:3.12-slim

# Install system dependencies required for building llama-cpp-python
RUN apt-get update && apt-get install -y \
    build-essential \
    cmake \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY requirements.txt .
# Install dependencies (wheels should be available for 3.12, but we have build tools just in case)
RUN pip install --no-cache-dir -r requirements.txt

COPY . .

# Run on port 8000
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
