
package com.codebase.backend.repository.dto;

import com.codebase.backend.repository.entity.Repository;
import java.time.LocalDateTime;

public class RepositoryResponse {

    private String id;
    private String projectId;
    private String name;
    private String repositoryUrl;
    private String defaultBranch;
    private String primaryLanguage;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public RepositoryResponse(Repository repository) {
        this.id = repository.getId();
        this.projectId = repository.getProject().getId();
        this.name = repository.getName();
        this.repositoryUrl = repository.getRepositoryUrl();
        this.defaultBranch = repository.getDefaultBranch();
        this.primaryLanguage = repository.getPrimaryLanguage();
       this.status = repository.getStatus().name();
        this.createdAt = repository.getCreatedAt();
        this.updatedAt = repository.getUpdatedAt();
    }

    public String getId() {
        return id;
    }

    public String getProjectId() {
        return projectId;
    }

    public String getName() {
        return name;
    }

    public String getRepositoryUrl() {
        return repositoryUrl;
    }

    public String getDefaultBranch() {
        return defaultBranch;
    }

    public String getPrimaryLanguage() {
        return primaryLanguage;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
