package com.app.controller;

import com.app.dto.AnalysisRequest;
import com.app.service.AnalysisService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping("/analyze")
    public Object analyze(@RequestBody AnalysisRequest request) {
        return analysisService.analyze(request);
    }
}
