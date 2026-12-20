
package com.codebase.backend.git.controller;

import com.codebase.backend.git.dto.GitComparisonResponse;
import com.codebase.backend.git.dto.GitFetchResponse;
import com.codebase.backend.git.dto.GitImpactResponse;
import com.codebase.backend.git.dto.GitFileDiffResponse;
import com.codebase.backend.git.service.GitChangeService;
import com.codebase.backend.git.service.GitImpactService;

import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/repositories/{id}/git")
public class GitChangeController {

    private final GitChangeService gitChangeService;
    private final GitImpactService gitImpactService;

    public GitChangeController(
            GitChangeService gitChangeService,
            GitImpactService gitImpactService) {

        this.gitChangeService = gitChangeService;
        this.gitImpactService = gitImpactService;
    }

    @PostMapping("/fetch")
    public GitFetchResponse fetchHistory(
            @PathVariable String id,
            @RequestParam(defaultValue = "50") int depth
    ) throws IOException {

        return gitChangeService.fetchHistory(id, depth);
    }

    @GetMapping("/compare")
    public GitComparisonResponse compareCommits(
            @PathVariable String id,
            @RequestParam String base,
            @RequestParam String head
    ) throws IOException {

        return gitChangeService.compareCommits(id, base, head);
    }


    @GetMapping("/diff")
    public GitFileDiffResponse getFileDiff(
            @PathVariable String id,
            @RequestParam String base,
            @RequestParam String head,
            @RequestParam String filePath
    ) throws IOException {

        return gitChangeService.getFileDiff(
                id,
                base,
                head,
                filePath
        );
    }
    @GetMapping("/impact")
    public GitImpactResponse analyzeGitImpact(
            @PathVariable String id,
            @RequestParam String base,
            @RequestParam String head
    ) throws IOException {

        return gitImpactService.analyzeGitImpact(
                id,
                base,
                head);
    }
}
