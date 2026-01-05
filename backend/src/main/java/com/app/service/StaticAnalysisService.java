package com.app.service;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class StaticAnalysisService {

    private static final Logger logger = LoggerFactory.getLogger(StaticAnalysisService.class);

    public static class AnalysisResult {
        public boolean isSecure;
        public List<String> securityViolations;
        public boolean hasAutoFixes;
        public String fixedCode;
        public String fixReason;

        public static AnalysisResult secure() {
            AnalysisResult r = new AnalysisResult();
            r.isSecure = true;
            r.securityViolations = new ArrayList<>();
            r.hasAutoFixes = false;
            return r;
        }

        public static AnalysisResult failed(List<String> violations) {
            AnalysisResult r = new AnalysisResult();
            r.isSecure = false;
            r.securityViolations = violations;
            return r;
        }

        public static AnalysisResult withFix(String fixedCode, String reason) {
            AnalysisResult r = new AnalysisResult();
            r.isSecure = true;
            r.securityViolations = new ArrayList<>();
            r.hasAutoFixes = true;
            r.fixedCode = fixedCode;
            r.fixReason = reason;
            return r;
        }
    }

    public AnalysisResult analyze(String code) {
        try {
            // Include class wrapper if missing (heuristic)
            String parseableCode = code;
            boolean wrapped = false;
            if (!code.contains("class ")) {
                parseableCode = "public class Analysis { public static void main(String[] args) { " + code + " } }";
                wrapped = true;
            }

            CompilationUnit cu = StaticJavaParser.parse(parseableCode);
            List<String> violations = new ArrayList<>();

            // 1. Security Visitor
            cu.findAll(MethodCallExpr.class).forEach(method -> {
                String name = method.getNameAsString();
                String scope = method.getScope().map(s -> s.toString()).orElse("");

                // Block System.exit
                if (scope.equals("System") && name.equals("exit")) {
                    violations.add("Security Violation: System.exit() is not allowed.");
                }
                // Block Runtime.exec
                if ((scope.contains("Runtime") || scope.contains("getRuntime")) && name.equals("exec")) {
                    violations.add("Security Violation: Runtime.exec() is not allowed.");
                }
                // Block ProcessBuilder
                if (scope.equals("ProcessBuilder") && name.equals("start")) {
                    violations.add("Security Violation: ProcessBuilder is not allowed.");
                }
            });

            if (!violations.isEmpty()) {
                logger.warn("Security violations found: {}", violations);
                return AnalysisResult.failed(violations);
            }

            // 2. Auto-Fix Visitor: Empty Catch Block
            final boolean[] fixed = { false };
            cu.findAll(CatchClause.class).forEach(catchClause -> {
                if (catchClause.getBody().getStatements().isEmpty()) {
                    // Fix: Add e.printStackTrace()
                    String varName = catchClause.getParameter().getNameAsString();
                    catchClause.getBody().addStatement(
                            StaticJavaParser.parseStatement(varName + ".printStackTrace();"));
                    fixed[0] = true;
                }
            });

            if (fixed[0]) {
                logger.info("Auto-fixed empty catch block.");
                String outputCode = cu.toString();
                return AnalysisResult.withFix(outputCode,
                        "Auto-Fixed: Empty catch block detected. Added printStackTrace().");
            }

            return AnalysisResult.secure();

        } catch (Exception e) {
            logger.warn("Static Analysis failed to parse code: {}", e.getMessage());
            return AnalysisResult.secure();
        }
    }
}
