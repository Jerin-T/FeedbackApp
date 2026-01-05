import re
import os
import logging
try:
    from llama_cpp import Llama
except ImportError:
    Llama = None
from .labels import LABELS, EXPLANATIONS
try:
    from .ast_analyzer import analyze_ast
except ImportError:
    analyze_ast = None

# Configure logger
logger = logging.getLogger(__name__)

import subprocess
import concurrent.futures

def execute_python(code: str, timeout: int = 10):
    """
    Executes Python code in a separate process.
    Returns:
        dict: { "success": bool, "output": str, "error": str }
    """
    try:
        # Run code as a standalone script
        process = subprocess.run(
            ["python", "-c", code],
            capture_output=True,
            text=True,
            timeout=timeout
        )
        
        if process.returncode == 0:
            return {
                "success": True, 
                "output": process.stdout,
                "error": None
            }
        else:
            return {
                "success": False,
                "output": process.stdout,
                "error": process.stderr
            }
    except subprocess.TimeoutExpired:
        return {
            "success": False, 
            "output": "", 
            "error": "Execution Timed Out (Limit: 10s)"
        }
    except Exception as e:
        return {
            "success": False,
            "output": "",
            "error": f"Internal Error: {str(e)}"
        }

MODEL_PATH = "app/ml/deepseek-coder-1.3b-instruct.Q4_K_M.gguf"
llm = None

# Initialize Model if available
try:
    if os.path.exists(MODEL_PATH):
        print("Loading DeepSeek-Coder model with llama-cpp-python...")
        
        # Performance Tuning
        # n_gpu_layers: -1 = Offload all layers to GPU (if supported). 0 = CPU only.
        # n_threads: Use physical cores minus 2 for overhead.
        # n_batch: Process 512 tokens at a time for faster prompt evaluation.
        threads = max(1, (os.cpu_count() or 4) - 2)
        
        llm = Llama(
            model_path=MODEL_PATH,
            n_ctx=2048,
            n_gpu_layers=-1, # Try GPU acceleration
            n_threads=threads, 
            n_batch=512,
            verbose=False
        )
        print(f"✅ DeepSeek-Coder model loaded. (Threads: {threads})")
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

def analyze_text(text: str, language: str = "java"):
    # 0. AST Analysis (Python Security & Syntax)
    # Check if language is explicitly python
    if language.lower() == "python" and analyze_ast:
        ast_result = analyze_ast(text)
        
        if not ast_result.get("syntax_valid", True):
            return {
                "severity": "MEDIUM",
                "rootCause": "Syntax Error",
                "suggestion": "Fix the syntax error.",
                "explanation": ast_result["error"],
                "method": "ast_parser"
            }
        
        if not ast_result.get("secure", True):
             return {
                "severity": "HIGH",
                "rootCause": "Security Policy Violation",
                "suggestion": "Remove restricted imports/calls.",
                "explanation": "Security Alert: " + "; ".join(ast_result["violations"]),
                "method": "ast_security"
            }

    # 1. Python Execution (Fast Path)
    # Only run if it's Python and AST passed (secure)
    if language.lower() == "python":
        logger.info("Executing Python code locally...")
        exec_result = execute_python(text)
        
        if exec_result["success"]:
            logger.info("Python execution successful. Returning output.")
            return {
                "executionOutput": exec_result["output"],
                "compilationErrors": []
            }
        
        # If failed, use error as context for AI
        logger.info("Python execution failed. Falling back to AI.")
        text = f"Code:\n{text}\n\nRuntime Error:\n{exec_result['error']}"
        # Proceed to Heuristics/LLM...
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