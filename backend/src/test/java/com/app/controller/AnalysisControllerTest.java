package com.app.controller;

import com.app.dto.AnalysisRequest;
import com.app.service.AnalysisService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.app.config.SecurityConfig;
import org.springframework.context.annotation.Import;

@WebMvcTest(AnalysisController.class)
@Import(SecurityConfig.class)
public class AnalysisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AnalysisService analysisService;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private com.app.security.JwtFilter jwtFilter; // Mock the filter to satisfy SecurityConfig

    @Test
    @org.springframework.security.test.context.support.WithMockUser // Bypass authentication
    public void testAnalyzeEndpoint() throws Exception {
        // Stub the filter chain
        org.mockito.Mockito.doAnswer(invocation -> {
            jakarta.servlet.FilterChain chain = invocation.getArgument(2);
            chain.doFilter(invocation.getArgument(0), invocation.getArgument(1));
            return null;
        }).when(jwtFilter).doFilter(any(), any(), any());

        AnalysisRequest request = new AnalysisRequest();
        request.setContent("System.out.println(\"test\");");

        when(analysisService.analyze(any(AnalysisRequest.class))).thenReturn(Map.of("status", "ok"));

        mockMvc.perform(post("/api/analyze")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }
}
