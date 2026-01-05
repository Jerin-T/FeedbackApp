from app.ml.ast_analyzer import analyze_ast

def test_valid_code():
    code = "print('Hello World')"
    result = analyze_ast(code)
    assert result["secure"] is True
    assert result["syntax_valid"] is True

def test_syntax_error():
    code = "def broken_function("
    result = analyze_ast(code)
    assert result["syntax_valid"] is False
    assert "Syntax Error" in result["error"]

def test_security_import_os():
    code = "import os\nos.system('ls')"
    result = analyze_ast(code)
    assert result["secure"] is False
    assert any("import of 'os'" in v.lower() for v in result["violations"])

def test_security_import_from_subprocess():
    code = "from subprocess import run"
    result = analyze_ast(code)
    assert result["secure"] is False
    assert any("import from 'subprocess'" in v.lower() for v in result["violations"])

def test_security_eval():
    code = "eval('1 + 1')"
    result = analyze_ast(code)
    assert result["secure"] is False
    assert any("function 'eval()'" in v.lower() for v in result["violations"])

def test_security_nested_call():
    code = "print(eval('1+1'))"
    result = analyze_ast(code)
    assert result["secure"] is False
    assert any("function 'eval()'" in v.lower() for v in result["violations"])
