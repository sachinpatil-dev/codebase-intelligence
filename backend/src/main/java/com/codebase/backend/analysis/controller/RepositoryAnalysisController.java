
package com.codebase.backend.analysis.controller;

import com.codebase.backend.analysis.dto.RepositoryAnalysisResponse;
import com.codebase.backend.analysis.service.RepositoryAnalysisService;

import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/repositories")
public class RepositoryAnalysisController {

    private final RepositoryAnalysisService repositoryAnalysisService;

    public RepositoryAnalysisController(
            RepositoryAnalysisService repositoryAnalysisService) {
        this.repositoryAnalysisService = repositoryAnalysisService;
    }

    @PostMapping("/{id}/analyze")
    public RepositoryAnalysisResponse analyzeRepository(
            @PathVariable String id) throws IOException {

        return repositoryAnalysisService.analyzeRepository(id);
    }
}
