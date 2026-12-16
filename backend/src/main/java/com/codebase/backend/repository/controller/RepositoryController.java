
package com.codebase.backend.repository.controller;

import com.codebase.backend.repository.dto.RegisterRepositoryRequest;
import com.codebase.backend.repository.dto.RepositoryResponse;
import com.codebase.backend.repository.dto.SourceFileContentResponse;
import com.codebase.backend.repository.service.RepositoryService;
import com.codebase.backend.repository.service.SourceFileContentService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/repositories")
public class RepositoryController {

    private final RepositoryService repositoryService;
    private final SourceFileContentService sourceFileContentService;

    public RepositoryController(
            RepositoryService repositoryService,
            SourceFileContentService sourceFileContentService) {

        this.repositoryService = repositoryService;
        this.sourceFileContentService = sourceFileContentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RepositoryResponse registerRepository(
            @Valid @RequestBody RegisterRepositoryRequest request) {

        return repositoryService.registerRepository(request);
    }

    @GetMapping
    public Page<RepositoryResponse> getAllRepositories(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        return repositoryService.getAllRepositories(
                page, size, sortBy, direction
        );
    }

    @GetMapping("/{id}")
    public RepositoryResponse getRepositoryById(@PathVariable String id) {

        return repositoryService.getRepositoryById(id);
    }

    @PostMapping("/{id}/clone")
    public RepositoryResponse cloneRepository(@PathVariable String id) {

        return repositoryService.cloneRepository(id);
    }

    @GetMapping("/{id}/files")
    public SourceFileContentResponse getFileContent(
            @PathVariable String id,
            @RequestParam String path) {

        return sourceFileContentService.getFileContent(id, path);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRepository(@PathVariable String id) {

        repositoryService.deleteRepository(id);
    }
}
