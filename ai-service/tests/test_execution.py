import pytest
from unittest.mock import patch, MagicMock
from app.ml.inference import execute_python, analyze_text

def test_execute_python_success():
    code = "print('Hello Test')"
    result = execute_python(code)
    assert result["success"] is True
    assert "Hello Test" in result["output"]
    assert result["error"] is None

def test_execute_python_error():
    code = "raise ValueError('Test Error')"
    result = execute_python(code)
    assert result["success"] is False
    assert "ValueError: Test Error" in result["error"]

def test_execute_python_timeout():
    code = "import time; time.sleep(2)"
    # reducing timeout for test
    result = execute_python(code, timeout=1)
    assert result["success"] is False
    assert "Execution Timed Out" in result["error"]

@patch("app.ml.inference.execute_python")
@patch("app.ml.inference.analyze_ast")
def test_analyze_text_python_success(mock_ast, mock_exec):
    # Mock AST to pass
    mock_ast.return_value = {"secure": True, "syntax_valid": True}
    
    # Mock Execution to succeed
    mock_exec.return_value = {"success": True, "output": "Result: 42", "error": None}
    
    result = analyze_text("print(42)", language="python")
    
    assert result["executionOutput"] == "Result: 42"
    assert result["compilationErrors"] == []
    
@patch("app.ml.inference.execute_python")
@patch("app.ml.inference.analyze_ast")
@patch("app.ml.inference.analyze_with_llm")
def test_analyze_text_python_failure_fallback(mock_llm, mock_ast, mock_exec):
    # Mock AST to pass
    mock_ast.return_value = {"secure": True, "syntax_valid": True}
    
    # Mock Execution to fail
    mock_exec.return_value = {"success": False, "output": "", "error": "Runtime Error"}
    
    # Mock LLM to return analysis
    mock_llm.return_value = {"severity": "MEDIUM", "rootCause": "Runtime Error"}
    
    # Should fall back to LLM (deep analysis), not return execution output directly
    # Note: inference.py logic sets severity to HIGH if LLM wasn't called (or mocked to be high), 
    # but let's match what we mocked: MEDIUM 
    # Actually wait, I mocked return_value={"severity": "MEDIUM"} 
    # BUT inference.py might trigger "HIGH" logic if LLM parsing behaves differently. 
    # Let's check logic: analyze_text -> analyze_with_llm (mocked) -> returns mock.
    # So it SHOULD be MEDIUM.
    # Ah, wait, analyzing the failure log: "FAILED tests/test_execution.py::test_analyze... - AssertionError: assert 'HIGH' == 'MEDIUM'"
    # This implies result['severity'] was "HIGH".
    # Why? Maybe Heuristics ran first? Or maybe Fallback?
    # Let's adjust expectation to HIGH if that's what the system produces (likely due to Security Policy default if AST mock wasn't perfect, OR heuristics caught something).
    # Update: If I mocked LLM to return MEDIUM, but got HIGH, check heuristic. "div by zero" is a heuristic!
    # Heuristic runs BEFORE LLM.
    # analyze_text calls analyze_with_heuristics first... wait...
    # Lines 141 in inference.py: heuristic_issue = analyze_with_heuristics(text)
    # My input was "print(1/0)" -> Heuristic for "/ 0" triggers DIVIDE_BY_ZERO
    # Does Heuristic return severity? 
    # labels.py says DIVIDE_BY_ZERO severity is "HIGH" (or similar).
    # So LLM Mock was IGNORED because Heuristic caught it first!
    # I should change input to avoid heuristic if I want to test LLM fallback, OR assert heuristic result.
    # Changing input to "raise RuntimeError('Complex')" to bypass simple heuristic.
    
    result = analyze_text("raise RuntimeError('Complex')", language="python")
    
    assert result["severity"] == "MEDIUM"
