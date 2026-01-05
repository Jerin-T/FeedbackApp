package com.app.service;

import com.app.dto.AnalysisRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class AnalysisServiceTest {

    @Mock
    private CompilerService compilerService;

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private StaticAnalysisService staticAnalysisService;

    @InjectMocks
    private AnalysisService analysisService;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);
        // Default behavior: AST is secure and has no fixes
        when(staticAnalysisService.analyze(anyString())).thenReturn(StaticAnalysisService.AnalysisResult.secure());
    }

    @Test
    public void testAnalyzeSuccessFastPath() {
        AnalysisRequest request = new AnalysisRequest();
        request.setContent("System.out.println(\"Success\");");

        CompilerService.ExecutionResult mockResult = CompilerService.ExecutionResult.success("Success");
        when(compilerService.execute(anyString())).thenReturn(mockResult);

        Map<String, Object> response = (Map<String, Object>) analysisService.analyze(request);

        assertEquals(Collections.emptyList(), response.get("compilationErrors"));
        assertEquals("Success", response.get("executionOutput"));
        assertNull(response.get("aiAnalysis"));
    }

    @Test
    public void testAnalyzeHeuristicMissingSemicolon() {
        AnalysisRequest request = new AnalysisRequest();
        request.setContent("System.out.println(\"Fail\")");

        CompilerService.ExecutionResult mockResult = CompilerService.ExecutionResult
                .compileError(List.of("Line 1: ';' expected"));
        when(compilerService.execute(anyString())).thenReturn(mockResult);

        Map<String, Object> response = (Map<String, Object>) analysisService.analyze(request);

        assertEquals(mockResult.compilationErrors, response.get("compilationErrors"));
        Map<String, Object> aiAnalysis = (Map<String, Object>) response.get("aiAnalysis");
        assertEquals("Syntax Error: Missing Semicolon", aiAnalysis.get("rootCause"));
        assertEquals("System.out.println(\"Fail\");", aiAnalysis.get("correctedCode"));
    }

    @Test
    public void testAnalyzeAiFallback() {
        AnalysisRequest request = new AnalysisRequest();
        request.setContent("some complex error");

        CompilerService.ExecutionResult mockResult = CompilerService.ExecutionResult
                .compileError(List.of("Line 10: unknown error"));
        when(compilerService.execute(anyString())).thenReturn(mockResult);

        // Mock AI service response
        Map<String, String> mockAiResponse = Map.of("explanation", "Complex logic error");
        when(restTemplate.postForObject(anyString(), any(), any())).thenReturn(mockAiResponse);

        Map<String, Object> response = (Map<String, Object>) analysisService.analyze(request);

        assertEquals(mockResult.compilationErrors, response.get("compilationErrors"));
        assertEquals(mockAiResponse, response.get("aiAnalysis"));
    }

    @Test
    public void testAnalyzeSecurityBlock() {
        AnalysisRequest request = new AnalysisRequest();
        request.setContent("System.exit(0);");

        StaticAnalysisService.AnalysisResult mockResult = StaticAnalysisService.AnalysisResult
                .failed(List.of("Security Violation"));
        when(staticAnalysisService.analyze(anyString())).thenReturn(mockResult);

        Map<String, Object> response = (Map<String, Object>) analysisService.analyze(request);

        Map<String, Object> aiAnalysis = (Map<String, Object>) response.get("aiAnalysis");
        assertEquals("HIGH", aiAnalysis.get("severity"));
        assertEquals("Security Policy Violation", aiAnalysis.get("rootCause"));
    }
}
