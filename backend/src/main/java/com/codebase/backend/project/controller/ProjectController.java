package com.codebase.backend.project.controller;
import com.codebase.backend.project.dto.UpdateProjectRequest;
import com.codebase.backend.project.dto.CreateProjectRequest;
import com.codebase.backend.project.dto.ProjectResponse;
import com.codebase.backend.project.service.ProjectService;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    public ProjectResponse createProject(@Valid @RequestBody CreateProjectRequest request) {
        return projectService.createProject(request);
    }

  @GetMapping
public Page<ProjectResponse> getAllProjects(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "createdAt") String sortBy,
        @RequestParam(defaultValue = "desc") String direction) {

    if (page < 0) {
        throw new IllegalArgumentException("Page number cannot be negative");
    }

    if (size < 1 || size > 100) {
        throw new IllegalArgumentException("Page size must be between 1 and 100");
    }
    if (!java.util.Set.of("name", "createdAt", "updatedAt", "primaryLanguage")
        .contains(sortBy)) {
    throw new IllegalArgumentException("Invalid sorting field");
}
if (!direction.equalsIgnoreCase("asc") &&
        !direction.equalsIgnoreCase("desc")) {
    throw new IllegalArgumentException("Sort direction must be asc or desc");
}

    return projectService.getAllProjects(page, size, sortBy, direction);
}
    @GetMapping("/{id}")
    public ProjectResponse getProjectById(@PathVariable String id) {
        return projectService.getProjectById(id);
    }
    @PutMapping("/{id}")
public ProjectResponse updateProject(
        @PathVariable String id,
        @Valid @RequestBody UpdateProjectRequest request) {

    return projectService.updateProject(id, request);
}

    @DeleteMapping("/{id}")
    public void deleteProject(@PathVariable String id) {
        projectService.deleteProject(id);
    }
}