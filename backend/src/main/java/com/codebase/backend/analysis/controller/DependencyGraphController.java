package com.codebase.backend.analysis.controller;

import com.codebase.backend.analysis.dto.graph.DependencyGraphResponse;
import com.codebase.backend.analysis.service.DependencyGraphService;

import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/repositories")
public class DependencyGraphController {

    private final DependencyGraphService dependencyGraphService;

    public DependencyGraphController(
            DependencyGraphService dependencyGraphService) {
        this.dependencyGraphService = dependencyGraphService;
    }

    @GetMapping("/{id}/dependencies/graph")
    public DependencyGraphResponse getDependencyGraph(
            @PathVariable String id) throws IOException {

        return dependencyGraphService.getDependencyGraph(id);
    }
}
