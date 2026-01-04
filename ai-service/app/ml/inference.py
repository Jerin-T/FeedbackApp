import re
import os
import logging
try:
    from llama_cpp import Llama
except ImportError:
    Llama = None
from .labels import LABELS, EXPLANATIONS

# Configure logger
logger = logging.getLogger(__name__)

MODEL_PATH = "app/ml/deepseek-coder-1.3b-instruct.Q4_K_M.gguf"
llm = None

# Initialize Model if available
try:
    if os.path.exists(MODEL_PATH):
        print("Loading DeepSeek-Coder model with llama-cpp-python...")
        llm = Llama(
            model_path=MODEL_PATH,
            n_ctx=2048,
            verbose=False
        )
        print("✅ DeepSeek-Coder model loaded.")
    else:
        print("⚠️ Model not found. Please run downloader.py")
except Exception as e:
    print(f"❌ Failed to load model: {e}")

def analyze_with_heuristics(text: str):
    # 1. Check for Division by Zero / ArithmeticException
    if re.search(r"java\.lang\.ArithmeticException", text) or re.search(r"/\s*0(\.0)?\b", text):
        logger.info("Heuristic trigger: DIVIDE_BY_ZERO")
        return "DIVIDE_BY_ZERO"

    # 2. Check for Array Index / ArrayIndexOutOfBoundsException
    if re.search(r"java\.lang\.ArrayIndexOutOfBoundsException", text):
        logger.info("Heuristic trigger: ARRAY_INDEX")
        return "ARRAY_INDEX"
        
    # 3. Check for Null Pointer / NullPointerException
    if re.search(r"java\.lang\.NullPointerException", text) or re.search(r"\bnull\b", text, re.IGNORECASE):
        logger.info("Heuristic trigger: NULL_POINTER")
        return "NULL_POINTER"
        
    return None

def analyze_with_llm(text: str):
    if not llm:
        return {
            "severity": "UNKNOWN",
            "rootCause": "Model not loaded",
            "suggestion": "Admin should run downloader.py",
            "explanation": "Local LLM is not available."
        }
    
    prompt = f"""### Instruction:
Analyze the following code snippet or error log. Provide the output in strictly the following format:
ROOT CAUSE: [The underlying reason]
SEVERITY: [LOW/MEDIUM/HIGH]
SUGGESTION: [Actionable advice to fix it]
FIXED CODE:
[The corrected code snippet]

Input:
{text}

### Response:
ROOT CAUSE:"""
    
    logger.info("Calling Local LLM (DeepSeek-Coder)...")
    
    # Generate response
    output = llm(
        prompt,
        max_tokens=512,
        stop=["###"],
        echo=False
    )
    
    response_text = output['choices'][0]['text']
    full_response = "ROOT CAUSE:" + response_text # Re-attach the start prompt

    # Parse fields using Regex
    severity_match = re.search(r"SEVERITY:\s*(HIGH|MEDIUM|LOW)", full_response, re.IGNORECASE)
    severity = severity_match.group(1).upper() if severity_match else "MEDIUM"

    suggestion_match = re.search(r"SUGGESTION:\s*(.*?)(?=FIXED CODE:|$)", full_response, re.DOTALL | re.IGNORECASE)
    suggestion = suggestion_match.group(1).strip() if suggestion_match else "Review the code logic."

    fixed_code_match = re.search(r"FIXED CODE:\s*(.*)", full_response, re.DOTALL | re.IGNORECASE)
    fixed_code = fixed_code_match.group(1).strip() if fixed_code_match else None

    # Explanation is everything before fixed code (cleaning up labels)
    explanation = full_response
    if fixed_code_match:
        explanation = full_response[:fixed_code_match.start()]
    
    # Clean up key names from explanation for display
    explanation = explanation.replace("ROOT CAUSE:", "").replace("SEVERITY:", "").replace(severity, "").replace("SUGGESTION:", "").replace(suggestion, "").strip()

    return {
        "severity": severity,
        "rootCause": "See explanation", # We could parse this too if needed, but explanation covers it
        "suggestion": suggestion,
        "explanation": explanation, 
        "correctedCode": fixed_code,
        "method": "deepseek_coder_1.3b"
    }

def analyze_text(text: str):
    # Try heuristics first
    heuristic_issue = analyze_with_heuristics(text)
    if heuristic_issue:
        explanation = EXPLANATIONS[heuristic_issue]
        logger.info(f"Returning heuristic result: {heuristic_issue}")
        return {
            "issue": heuristic_issue,
            "confidence": 1.0,
            **explanation,
            "method": "heuristic_rule"
        }

    # Fallback to Local LLM
    try:
        return analyze_with_llm(text)
    except Exception as e:
        return {
             "severity": "UNKNOWN",
             "explanation": f"Analysis failed: {str(e)}"
        }
