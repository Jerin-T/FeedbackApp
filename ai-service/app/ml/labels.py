LABELS = {
    0: "DIVIDE_BY_ZERO",
    1: "NULL_POINTER",
    2: "ARRAY_INDEX",
    3: "UNKNOWN"
}

EXPLANATIONS = {
    "DIVIDE_BY_ZERO": {
        "severity": "HIGH",
        "suggestion": "Check divisor before division",
        "explanation": "Division by zero causes ArithmeticException in Java",
        "correctedCode": "if (divisor != 0) {\n    result = dividend / divisor;\n} else {\n    // Handle zero case\n}"
    },
    "NULL_POINTER": {
        "severity": "HIGH",
        "suggestion": "Ensure object is initialized",
        "explanation": "Null reference access detected",
        "correctedCode": "if (obj != null) {\n    obj.method();\n}"
    },
    "ARRAY_INDEX": {
        "severity": "HIGH",
        "suggestion": "Check array bounds (index must be < length)",
        "explanation": "Accessing an array index that is out of bounds causes a runtime crash.",
        "correctedCode": "if (index >= 0 && index < array.length) {\n    val = array[index];\n}"
    },
    "UNKNOWN": {
        "severity": "MEDIUM",
        "suggestion": "Manual review required",
        "explanation": "Model could not classify this input"
    }
}
