package com.app.service;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class StaticAnalysisServiceTest {

    private final StaticAnalysisService service = new StaticAnalysisService();

    @Test
    public void testSecureCode() {
        String code = "System.out.println(\"Hello\");";
        StaticAnalysisService.AnalysisResult result = service.analyze(code);
        assertTrue(result.isSecure);
        assertFalse(result.hasAutoFixes);
        assertTrue(result.securityViolations.isEmpty());
    }

    @Test
    public void testSecurityViolationSystemExit() {
        String code = "System.exit(0);";
        StaticAnalysisService.AnalysisResult result = service.analyze(code);
        assertFalse(result.isSecure);
        assertTrue(result.securityViolations.stream().anyMatch(v -> v.contains("System.exit")));
    }

    @Test
    public void testSecurityViolationRuntimeExec() {
        String code = "Runtime.getRuntime().exec(\"calc\");";
        StaticAnalysisService.AnalysisResult result = service.analyze(code);
        assertFalse(result.isSecure);
        assertTrue(result.securityViolations.stream().anyMatch(v -> v.contains("Runtime.exec")));
    }

    @Test
    public void testAutoFixEmptyCatch() {
        String code = "try { int x = 1; } catch (Exception e) {}";
        StaticAnalysisService.AnalysisResult result = service.analyze(code);
        assertTrue(result.isSecure);
        assertTrue(result.hasAutoFixes);
        assertTrue(result.fixedCode.contains("e.printStackTrace()"));
        assertEquals("Auto-Fixed: Empty catch block detected. Added printStackTrace().", result.fixReason);
    }
}
