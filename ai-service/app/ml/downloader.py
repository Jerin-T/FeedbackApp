import os
import requests
from tqdm import tqdm

MODEL_URL = "https://huggingface.co/TheBloke/deepseek-coder-1.3b-instruct-GGUF/resolve/main/deepseek-coder-1.3b-instruct.Q4_K_M.gguf"
MODEL_PATH = "app/ml/deepseek-coder-1.3b-instruct.Q4_K_M.gguf"

def download_model():
    if os.path.exists(MODEL_PATH):
        print(f" Model already exists at {MODEL_PATH}")
        return

    print(f"⬇️ Downloading DeepSeek-Coder 1.3B (approx 800MB)...")
    os.makedirs(os.path.dirname(MODEL_PATH), exist_ok=True)
    
    response = requests.get(MODEL_URL, stream=True)
    total_size = int(response.headers.get('content-length', 0))
    
    with open(MODEL_PATH, "wb") as file, tqdm(
        desc=MODEL_PATH,
        total=total_size,
        unit='iB',
        unit_scale=True,
        unit_divisor=1024,
    ) as bar:
        for data in response.iter_content(chunk_size=1024):
            size = file.write(data)
            bar.update(size)
            
    print("\n Download complete!")

if __name__ == "__main__":
    download_model()
