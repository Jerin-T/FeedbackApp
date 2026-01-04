import pytest
from unittest.mock import patch
from app.ml.inference import analyze_with_heuristics, analyze_with_llm

def test_analyze_with_heuristics_divide_by_zero():
    text = "Error: java.lang.ArithmeticException: / by zero"
    result = analyze_with_heuristics(text)
    assert result == "DIVIDE_BY_ZERO"

def test_analyze_with_heuristics_array_index():
    text = "Exception in thread 'main' java.lang.ArrayIndexOutOfBoundsException: Index 5 out of bounds"
    result = analyze_with_heuristics(text)
    assert result == "ARRAY_INDEX"

def test_analyze_with_heuristics_null_pointer():
    text = "Something went wrong: java.lang.NullPointerException at line 10"
    result = analyze_with_heuristics(text)
    assert result == "NULL_POINTER"

def test_analyze_with_heuristics_none():
    text = "Hello world, no error here"
    result = analyze_with_heuristics(text)
    assert result is None

@patch("app.ml.inference.llm")
def test_analyze_with_llm_parsing(mock_llm_instance):
    # Setup mock return
    mock_llm_instance.return_value = {
        'choices': [{
            'text': " ROOT CAUSE: Logic error\nSEVERITY: HIGH\nSUGGESTION: Fix the loop\nFIXED CODE:\nfor i in range(10):"
        }]
    }
    
    result = analyze_with_llm("test code")
    
    assert result["severity"] == "HIGH"
    assert "Fix the loop" in result["suggestion"]
    assert result["correctedCode"] == "for i in range(10):"
    assert result["method"] == "deepseek_coder_1.3b"

@patch("app.ml.inference.llm", None)
def test_analyze_with_llm_no_model():
    result = analyze_with_llm("test code")
    assert result["severity"] == "UNKNOWN"
    assert "Model not loaded" in result["rootCause"]
