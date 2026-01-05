import ast
import logging

logger = logging.getLogger(__name__)

# Blocked modules for security
BLOCKED_MODULES = {"os", "subprocess", "sys", "shutil", "socket", "pickle"}
# Blocked functions (built-ins)
BLOCKED_FUNCTIONS = {"eval", "exec", "open", "__import__", "input"}

class SecurityVisitor(ast.NodeVisitor):
    def __init__(self):
        self.violations = []

    def visit_Import(self, node):
        for alias in node.names:
            if alias.name.split('.')[0] in BLOCKED_MODULES:
                self.violations.append(f"Security Alert: Import of '{alias.name}' is restricted.")
        self.generic_visit(node)

    def visit_ImportFrom(self, node):
        if node.module and node.module.split('.')[0] in BLOCKED_MODULES:
             self.violations.append(f"Security Alert: Import from '{node.module}' is restricted.")
        self.generic_visit(node)

    def visit_Call(self, node):
        if isinstance(node.func, ast.Name):
            if node.func.id in BLOCKED_FUNCTIONS:
                self.violations.append(f"Security Alert: Function '{node.func.id}()' is restricted.")
        self.generic_visit(node)

def analyze_ast(code: str) -> dict:
    try:
        # 1. Syntax Check
        tree = ast.parse(code)
    except SyntaxError as e:
        return {
            "secure": True, # It's not insecure, it's just broken
            "syntax_valid": False,
            "error": f"Syntax Error on line {e.lineno}: {e.msg}"
        }
    except Exception as e:
        return {
             "secure": True,
             "syntax_valid": False,
             "error": f"Parser Error: {str(e)}"
        }

    # 2. Security Check (Visitor)
    visitor = SecurityVisitor()
    visitor.visit(tree)

    if visitor.violations:
        return {
            "secure": False,
            "syntax_valid": True,
            "violations": visitor.violations
        }

    return {
        "secure": True,
        "syntax_valid": True
    }