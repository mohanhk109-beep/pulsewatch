package com.pulsewatch.controller;

import com.pulsewatch.dto.AiAnalysisResponse;
import com.pulsewatch.service.AiAnalysisService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/monitored-apis/{apiId}/results/{resultId}/analysis")
public class AiAnalysisController {

    private final AiAnalysisService analysisService;

    public AiAnalysisController(AiAnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping
    public AiAnalysisResponse analyze(@AuthenticationPrincipal Jwt user,
                                      @PathVariable Long apiId,
                                      @PathVariable Long resultId) {
        return analysisService.analyze(user.getSubject(), apiId, resultId);
    }
}
