
package com.codebase.backend.analysis.controller;

import com.codebase.backend.analysis.dto.impact.ChangeImpactResponse;
import com.codebase.backend.analysis.service.ChangeImpactService;

import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/repositories")
public class ChangeImpactController {

    private final ChangeImpactService changeImpactService;

    public ChangeImpactController(
            ChangeImpactService changeImpactService) {
        this.changeImpactService = changeImpactService;
    }

    @GetMapping("/{id}/changes/impact")
    public ChangeImpactResponse analyzeChangeImpact(
            @PathVariable String id,
            @RequestParam String filePath) throws IOException {

        return changeImpactService.analyzeChange(id, filePath);
    }
}
