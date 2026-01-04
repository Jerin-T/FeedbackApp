import os
import sys

# Ensure we can import from app
sys.path.append(os.getcwd())

from llama_cpp import Llama

MODEL_PATH = os.path.abspath("app/ml/deepseek-coder-1.3b-instruct.Q4_K_M.gguf")

if not os.path.exists(MODEL_PATH):
    print(f"Model file not found at {MODEL_PATH}")
    sys.exit(1)

print(f"Loading model from {MODEL_PATH} with llama-cpp-python...")
try:
    llm = Llama(
        model_path=MODEL_PATH,
        n_ctx=2048,
        verbose=True
    )
    print("Model loaded successfully.")
    
    prompt = "int a = 10;"
    print(f"Testing inference with prompt: '{prompt}'")
    
    output = llm(
        prompt,
        max_tokens=32,
        stop=["###"],
        echo=False
    )
    response = output['choices'][0]['text']
    print("Response:", response)

except Exception as e:
    print(f"Caught exception: {e}")
    import traceback
    traceback.print_exc()
