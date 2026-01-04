package com.app.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.app.dto.AnalysisRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
public class AnalysisService {

        private static final Logger logger = LoggerFactory.getLogger(AnalysisService.class);

        private final RestTemplate restTemplate;
        private final String aiServiceUrl;
        private final String internalKey;
        private final CompilerService compilerService;

        public AnalysisService(
                        RestTemplate restTemplate,
                        @Value("${ai.service.url}") String aiServiceUrl,
                        @Value("${internal.key}") String internalKey,
                        CompilerService compilerService) {
                this.restTemplate = restTemplate;
                this.aiServiceUrl = aiServiceUrl;
                this.internalKey = internalKey;
                this.compilerService = compilerService;
        }

        public Object analyze(AnalysisRequest request) {
                logger.info("Received analysis request. Length: {}",
                                request.getContent() != null ? request.getContent().length() : 0);

                // 1. Run Compiler & Execution
                CompilerService.ExecutionResult result = compilerService.execute(request.getContent());

                // CASE A: Compilation Failed
                if (!result.compilationSuccess) {
                        String errorContext = "Code:\n" + request.getContent() + "\n\nCompilation Errors:\n"
                                        + String.join("\n", result.compilationErrors);

                        // ⚡ Optimization: Try Heuristics first to avoid AI latency for simple typos
                        Map<String, Object> heuristicResult = checkSyntaxHeuristics(request.getContent(),
                                        result.compilationErrors);
                        if (heuristicResult != null) {
                                logger.info("Result source: BACKEND (Heuristic)");
                                return Map.of(
                                                "compilationErrors", result.compilationErrors,
                                                "aiAnalysis", heuristicResult);
                        }

                        // Fallback to AI (Slow Path)
                        logger.info("No heuristic match. Falling back to AI analysis...");
                        Object aiResult = callAiService(errorContext);

                        logger.info("Result source: AI SERVICE");
                        return Map.of(
                                        "compilationErrors", result.compilationErrors,
                                        "aiAnalysis", aiResult);
                }

                // CASE B: Execution Succeeded (Fast Path ⚡)
                if (result.executionSuccess) {
                        logger.info("Result source: BACKEND (Execution)");
                        return Map.of(
                                        "compilationErrors", java.util.Collections.emptyList(),
                                        "executionOutput", result.output != null ? result.output : "");
                }

                // CASE C: Runtime Error (Slow Path 🐢 -> Call AI)
                // Short-circuit for Timeouts to avoid AI wait
                if (result.error != null && result.error.contains("Execution timed out")) {
                        logger.info("Result source: BACKEND (Timeout)");
                        return Map.of(
                                        "compilationErrors", java.util.Collections.emptyList(),
                                        "executionOutput", result.output != null ? result.output : "",
                                        "aiAnalysis", Map.of(
                                                        "severity", "HIGH",
                                                        "rootCause", "Execution Timeout",
                                                        "suggestion",
                                                        "Check loop conditions, recursion, or heavy operations.",
                                                        "explanation",
                                                        "The code execution was stopped because it ran for longer than 10 seconds. This usually indicates an infinite loop or an extremely slow operation."));
                }

                // Use stderr (stack trace) as the input for AI
                logger.info("Runtime error detected. Calling AI for analysis...");
                String errorContext = "Code:\n" + request.getContent() + "\n\nRuntime Error:\n" + result.error;
                Object aiResult = callAiService(errorContext);

                logger.info("Result source: AI SERVICE");
                return Map.of(
                                "compilationErrors", java.util.Collections.emptyList(),
                                "executionOutput", result.output != null ? result.output : "", // Include partial output
                                                                                               // if any
                                "aiAnalysis", aiResult != null ? aiResult : "No result");
        }

        private Object callAiService(String content) {
                try {
                        HttpHeaders headers = new HttpHeaders();
                        headers.setContentType(MediaType.APPLICATION_JSON);
                        headers.set("X-INTERNAL-KEY", internalKey);

                        Map<String, Object> payload = Map.of(
                                        "content", content,
                                        "type", "log");

                        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);

                        return restTemplate.postForObject(
                                        aiServiceUrl + "/analyze",
                                        entity,
                                        Object.class);
                } catch (Exception e) {
                        return Map.of(
                                        "severity", "UNKNOWN",
                                        "explanation", "AI Analysis unavailable: " + e.getMessage());
                }

        }

        private Map<String, Object> checkSyntaxHeuristics(String code, java.util.List<String> errors) {
                String combinedErrors = String.join(" ", errors);
                logger.debug("Checking heuristics for errors: {}", combinedErrors);

                for (String error : errors) {
                        java.util.regex.Matcher lineMatcher = java.util.regex.Pattern.compile("Line (\\d+):")
                                        .matcher(error);
                        if (!lineMatcher.find())
                                continue;

                        int lineNum = Integer.parseInt(lineMatcher.group(1));

                        // Missing Semicolon
                        if (error.contains("';' expected")) {
                                String[] codeLines = code.split("\\r?\\n", -1);
                                if (lineNum > 0 && lineNum <= codeLines.length) {
                                        String targetLine = codeLines[lineNum - 1];
                                        // If the reported line already has a semicolon, the missing one is likely
                                        // on the previous line (common with wrapped statements)
                                        if (targetLine.trim().endsWith(";") && lineNum > 1) {
                                                lineNum--;
                                                targetLine = codeLines[lineNum - 1];
                                        }

                                        if (!targetLine.trim().endsWith(";") && !targetLine.trim().isEmpty()
                                                        && !targetLine.trim().endsWith("{")
                                                        && !targetLine.trim().endsWith("}")) {
                                                codeLines[lineNum - 1] = targetLine + ";";
                                                String corrected = String.join("\n", codeLines);
                                                return Map.of(
                                                                "severity", "LOW",
                                                                "rootCause", "Syntax Error: Missing Semicolon",
                                                                "explanation",
                                                                "Line " + lineNum + " is missing a semicolon ';'.",
                                                                "suggestion",
                                                                "Add ';' at the end of line " + lineNum + ".",
                                                                "correctedCode", corrected);
                                        }
                                }
                        }

                        // Statement Outside Method (Common beginner mistake)
                        // Compiler usually says "<identifier> expected" or "illegal start of type" when
                        // it sees statements at class level
                        if (error.contains("<identifier> expected") || error.contains("illegal start of type"))

                        {
                                String[] codeLines = code.split("\\r?\\n", -1);
                                if (lineNum > 0 && lineNum <= codeLines.length) {
                                        String targetLine = codeLines[lineNum - 1].trim();
                                        // Check if it looks like a statement (method call, assignment, sysout)
                                        boolean isStatement = targetLine.startsWith("System.out.println") ||
                                                        targetLine.contains("(") && targetLine.endsWith(")") ||
                                                        targetLine.contains("(") && targetLine.endsWith(");");

                                        if (isStatement) {
                                                return Map.of(
                                                                "severity", "HIGH",
                                                                "rootCause", "Syntax Error: Statement Outside Method",
                                                                "explanation",
                                                                "Code statements like print or method calls must be inside a method (like 'main').",
                                                                "suggestion",
                                                                "Move this line inside 'public static void main(String[] args) { ... }'.",
                                                                "correctedCode",
                                                                "public static void main(String[] args) {\n    "
                                                                                + targetLine
                                                                                + "\n}" // Rough suggestion to wrap it
                                                );
                                        }
                                }
                        }

                        // Unclosed String Literal
                        if (error.contains("unclosed string literal")) {
                                String[] codeLines = code.split("\\r?\\n", -1);
                                if (lineNum > 0 && lineNum <= codeLines.length) {
                                        String targetLine = codeLines[lineNum - 1];
                                        // Smarter: Insert quote BEFORE trailing punctuation/brackets
                                        // Matches starting quote + content, then captures trailing code-closing chars
                                        String correctedLine = targetLine.replaceFirst("(\"[^\"]*?)([)\\]\\},;\\s]*$)",
                                                        "$1\"$2");

                                        if (!correctedLine.equals(targetLine)) {
                                                codeLines[lineNum - 1] = correctedLine;
                                                String corrected = String.join("\n", codeLines);
                                                return Map.of(
                                                                "severity", "LOW",
                                                                "rootCause", "Syntax Error: Unclosed String Literal",
                                                                "explanation",
                                                                "Line " + lineNum + " has an unclosed string literal.",
                                                                "suggestion",
                                                                "Add a closing double quote '\"' on line " + lineNum
                                                                                + ".",
                                                                "correctedCode", corrected);
                                        }
                                }
                        }
                }

                // Variable heuristics (can be multi-token, so we keep the combined check)
                if (combinedErrors.contains("cannot find symbol") && combinedErrors.contains("variable")) {
                        java.util.regex.Matcher m = java.util.regex.Pattern.compile("variable\\s+(\\w+)")
                                        .matcher(combinedErrors);
                        if (m.find()) {
                                String varName = m.group(1);
                                logger.debug("Heuristic: Found possible undeclared variable '{}'", varName);
                                // Safer: only fix if we find an assignment pattern 'var = ...'
                                String assignmentPattern = "\\b" + varName + "\\s*=[^=]";
                                if (java.util.regex.Pattern.compile(assignmentPattern).matcher(code).find()) {
                                        logger.debug("Heuristic: Match found for assignment of '{}'", varName);
                                        return Map.of(
                                                        "severity", "MEDIUM",
                                                        "rootCause", "Syntax Error: Undeclared Variable",
                                                        "explanation",
                                                        "The variable '" + varName + "' is used but not declared.",
                                                        "suggestion",
                                                        "Declare the variable (e.g., 'int " + varName + " = ...').",
                                                        "correctedCode",
                                                        code.replaceFirst("\\b" + varName + "(\\s*=)",
                                                                        "int " + varName + "$1"));
                                } else {
                                        logger.debug("Heuristic: No assignment found for '{}'", varName);
                                }
                        }
                }

                return null; // No heuristic match -> Use AI
        }
}
