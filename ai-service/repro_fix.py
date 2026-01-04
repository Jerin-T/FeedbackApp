import os
import sys

# Ensure we can import from app
sys.path.append(os.getcwd())

from ctransformers import AutoModelForCausalLM

MODEL_PATH = "app/ml/deepseek-coder-1.3b-instruct.Q4_K_M.gguf"

if not os.path.exists(MODEL_PATH):
    print(f"Model file not found at {MODEL_PATH}")
    sys.exit(1)

print(f"Loading model from {MODEL_PATH} WITHOUT forced model_type...")
try:
    # REMOVED model_type="llama"
    llm = AutoModelForCausalLM.from_pretrained(
        MODEL_PATH,
        # model_type="llama", 
        context_length=2048
    )
    print("Model loaded successfully.")
    
    prompt = "int a = 10;"
    print(f"Testing inference with prompt: '{prompt}'")
    
    response = llm(prompt)
    print("Response:", response)

except Exception as e:
    print(f"Caught exception: {e}")
    import traceback
    traceback.print_exc()
