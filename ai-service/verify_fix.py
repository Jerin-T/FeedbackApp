
import sys
import os
import time

# Add the current directory to sys.path
sys.path.append(os.getcwd())

from app.ml.inference import analyze_text

snippet = """
public class LErrorDemo {
    public static void main(String[] args)
    {
        int num = 789;
        int reversednum = 0;
        int remainder;

        while (num != 0) {
            // to obtain modulus % sign should
            // have been used instead of /
            remainder = num / 10;
            reversednum = reversednum * 10 + remainder;
            num /= 10;
        }
    }
}
"""

print("--- Testing Corrected Code Gen ---")
start = time.time()
# This triggers LLM because heuristics likely won't catch "num / 10" unless I added one.
# I added valid-div-by-zero heuristic, but this is valid syntax, just wrong logic.
result = analyze_text(snippet)
print(f"Result Keys: {result.keys()}")
print(f"Corrected Code: {result.get('correctedCode')}")
print(f"Explanation: {result.get('explanation')}")
print(f"Time: {time.time() - start:.4f}s")
