package com.codebase.backend.project.dto;

import com.codebase.backend.project.entity.Project;
import java.time.LocalDateTime;

public class ProjectResponse {

    private String id;
    private String name;
    private String description;
    private String repositoryUrl;
    private String primaryLanguage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ProjectResponse(Project project) {
        this.id = project.getId();
        this.name = project.getName();
        this.description = project.getDescription();
        this.repositoryUrl = project.getRepositoryUrl();
        this.primaryLanguage = project.getPrimaryLanguage();
        this.createdAt = project.getCreatedAt();
        this.updatedAt = project.getUpdatedAt();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getRepositoryUrl() {
        return repositoryUrl;
    }

    public String getPrimaryLanguage() {
        return primaryLanguage;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}